"""Export the pinned E5 checkpoint and check token and embedding parity."""
import argparse
import json
from pathlib import Path

import numpy as np
import onnxruntime as ort
from onnxruntime.quantization import QuantType, quantize_dynamic
from onnxruntime_extensions import SentencepieceTokenizer, get_library_path, make_onnx_model
from onnxruntime_extensions._cuops import SingleOpGraph
import torch
from transformers import AutoModel, AutoTokenizer


class Encoder(torch.nn.Module):
    def __init__(self, model):
        super().__init__()
        self.model = model

    def forward(self, input_ids, attention_mask):
        hidden = self.model(input_ids=input_ids, attention_mask=attention_mask).last_hidden_state
        mask = attention_mask.unsqueeze(-1)
        return torch.nn.functional.normalize((hidden * mask).sum(1) / mask.sum(1))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('source', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    torch.set_num_threads(2)
    tokenizer = AutoTokenizer.from_pretrained(args.source, local_files_only=True)
    model = Encoder(AutoModel.from_pretrained(args.source, local_files_only=True, attn_implementation='eager').eval()).eval()
    graph = SingleOpGraph.build_graph(SentencepieceTokenizer,
                                      model=(args.source/'sentencepiece.bpe.model').read_bytes())
    token_path = args.output/'tokenizer.onnx'
    token_path.write_bytes(make_onnx_model(graph).SerializeToString())
    options = ort.SessionOptions()
    options.intra_op_num_threads = 2
    options.register_custom_ops_library(get_library_path())
    sp = ort.InferenceSession(str(token_path), options, providers=['CPUExecutionProvider'])
    sentences = ['query: Informar local.\nWhere’s the café?', 'query: Preservar a ação.\nElla no viajó.',
                 'query: Preservar o sujeito.\nLéo a appelé Zoé.', 'query: Preservar horário.\nÈ già mezzogiorno.']
    inputs = tokenizer(sentences[:1], return_tensors='pt')
    for sentence in sentences:
        feed = dict(inputs=[sentence], nbest_size=np.array([0], np.int64),
                    alpha=np.array([0], np.float32), add_bos=[True], add_eos=[True],
                    reverse=[False], fairseq=[True])
        tokens = sp.run(['tokens'], feed)[0].tolist()
        if tokens != tokenizer(sentence)['input_ids']:
            raise ValueError(f'Tokenização divergente: {tokens} != {tokenizer(sentence)["input_ids"]}')
    fp32 = args.output/'encoder-fp32.onnx'
    int8 = args.output/'encoder.onnx'
    with torch.no_grad():
        torch.onnx.export(model, (inputs.input_ids, inputs.attention_mask), str(fp32),
                          input_names=['input_ids','attention_mask'], output_names=['embedding'],
                          opset_version=17, dynamo=False,
                          dynamic_axes={key:{0:'batch',1:'tokens'} for key in ('input_ids','attention_mask')})
    quantize_dynamic(str(fp32), str(int8), weight_type=QuantType.QInt8)
    report = {'tokenization_cases':len(sentences)}
    for path in (fp32,int8):
        session = ort.InferenceSession(str(path),options,providers=['CPUExecutionProvider'])
        pairs = []
        for sentence in sentences:
            batch = tokenizer([sentence],return_tensors='pt')
            with torch.no_grad():
                expected = model(batch.input_ids,batch.attention_mask).numpy()
            result = session.run(None,{k:batch[k].numpy() for k in ('input_ids','attention_mask')})[0]
            pairs.append((expected,result))
        expected,result = map(np.concatenate,zip(*pairs))
        report[path.name] = dict(bytes=path.stat().st_size, min_cosine=float(np.min(np.sum(expected*result,axis=1))),
                                 max_abs_error=float(np.max(np.abs(expected-result))))
    (args.output/'parity.json').write_text(json.dumps(report,indent=2)+'\n')
    print(json.dumps(report))


if __name__ == '__main__':
    main()
