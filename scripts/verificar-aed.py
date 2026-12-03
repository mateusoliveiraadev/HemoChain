"""Compila e executa U1/U2 em C e compara resultados calculados por C e Java.
Sem bibliotecas Python externas. Artefatos somente em target/.
"""
import argparse
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys

raiz = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--zig", type=Path, help="Caminho de zig/zig.exe, caso GCC/Clang nao estejam no PATH")
parser.add_argument("--usar-saida-java", action="store_true", help="Apos rodar os testes Java, reutiliza target/aed-java.txt")
args = parser.parse_args()
os.chdir(raiz)
destino = raiz / "target"
destino.mkdir(exist_ok=True)
zig = args.zig or destino / "ferramentas-c/ziglang/zig.exe"
compilador = shutil.which("gcc") or shutil.which("clang")
if args.zig or not compilador:
    if not zig.is_file():
        sys.exit("Instale um compilador C ou informe --zig CAMINHO. Veja docs/aed/demonstracao.md.")
    comando = [str(zig.resolve()), "cc"]
else:
    comando = [compilador]

if not args.usar_saida_java:
    maven = [str(raiz / "mvnw.cmd")] if os.name == "nt" else ["sh", str(raiz / "mvnw")]
    subprocess.run(maven + ["-Dtest=CompatibilidadeHemaciasTest,EstoqueFefoTest,IndiceEstoqueHashTest,VizinhoMaisProximoTest,DemonstracaoAedServiceTest", "test"], check=True)

extensao = ".exe" if os.name == "nt" else ""
for unidade, nomes in [("u1", ["estoque", "fila", "pilha", "main"]),
                       ("u2", ["compatibilidade_u2", "fefo_u2", "hash_u2", "rota_u2", "alocacao_u2", "demo_u2"])]:
    executavel = destino / ("aed-" + unidade + extensao)
    fontes = [str(raiz / "estrutura-dados-c/src" / (nome + ".c")) for nome in nomes]
    subprocess.run(comando + ["-std=c11", "-Wall", "-Wextra", "-Werror"] + fontes + ["-lm", "-o", str(executavel)], check=True)
    saida = subprocess.check_output([str(executavel)], text=True)
    (destino / ("aed-" + ("c" if unidade == "u2" else "u1") + ".txt")).write_text(saida, encoding="utf-8")
    print(unidade.upper() + ": compilado e executado com sucesso")

c = (destino / "aed-c.txt").read_text(encoding="utf-8").splitlines()
java = (destino / "aed-java.txt").read_text(encoding="utf-8").splitlines()
if len(c) != 6 or c != java:
    sys.exit("Resultados C e Java divergentes; compare target/aed-c.txt e target/aed-java.txt")
resumo = {"status": "APROVADO", "compilador": comando, "linhas_iguais": len(c), "saida": c,
          "escopo": "Mesma entrada fixa de 2026-12-03; nao prova equivalencia para toda entrada possivel."}
(destino / "aed-equivalencia.json").write_text(json.dumps(resumo, indent=2, ensure_ascii=False), encoding="utf-8")
print("EQUIVALENCIA C/JAVA: 64 pares, FEFO, hash, alocacoes, rota e distancia iguais")
