"""Encode E5 inputs using the existing Transformers training environment."""
import json
import sys

import numpy as np
import torch
from transformers import AutoModel, AutoTokenizer


def main():
    path, output = sys.argv[1:]
    texts = json.load(sys.stdin)
    tokenizer = AutoTokenizer.from_pretrained(path, local_files_only=True)
    model = AutoModel.from_pretrained(path, local_files_only=True).eval()
    torch.set_num_threads(2)
    batches = []
    with torch.inference_mode():
        for i in range(0, len(texts), 16):
            inputs = tokenizer(texts[i:i+16], padding=True, truncation=True,
                               max_length=512, return_tensors='pt')
            hidden = model(**inputs).last_hidden_state
            mask = inputs.attention_mask.unsqueeze(-1)
            pooled = (hidden * mask).sum(dim=1) / mask.sum(dim=1)
            batches.append(torch.nn.functional.normalize(pooled).numpy())
    np.save(output, np.concatenate(batches), allow_pickle=False)


if __name__ == '__main__':
    main()
