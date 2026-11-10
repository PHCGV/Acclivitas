import argparse
from pathlib import Path
import uvicorn
from .api import create_app
from .models import verify_import
from .runner import ROOT


def main():
    parser = argparse.ArgumentParser(description="Acclivitas · bancada local de avaliação")
    parser.add_argument("--port", type=int, default=8765)
    parser.add_argument("--data-dir", type=Path, default=ROOT/".tooling/llm-bench")
    parser.add_argument("--import-model", type=Path, help="Importar o arquivo oficial antes de iniciar")
    args = parser.parse_args()
    if not 1024 <= args.port <= 65535:
        parser.error("Escolha uma porta entre 1024 e 65535.")
    app = create_app(args.data_dir)
    if args.import_model:
        model = verify_import(args.import_model, args.data_dir)
        app.state.store.set_setting("model", model)
        print("Modelo importado; SHA-256 corresponde ao artefato publicado.", flush=True)
    print(f"Bancada local: http://127.0.0.1:{args.port}", flush=True)
    uvicorn.run(app, host="127.0.0.1", port=args.port, workers=1)


if __name__ == "__main__":
    main()
