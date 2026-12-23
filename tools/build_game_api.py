#!/usr/bin/env python3
"""Genera renpy-api-game.json a partir de la documentación markdown del juego.

Lee los .md de docs/api (API.md, FUNCIONES.md, INTERNAS.md...) y produce un JSON
con clases, métodos y funciones que el plugin de WebStorm usa para autocompletar,
resaltar y mostrar documentación.

Uso (desde la raíz del proyecto del juego):
    python build_game_api.py
    python build_game_api.py --project RUTA_DEL_JUEGO
    python build_game_api.py --docs docs/api --out renpy-api-game.json

Requiere Python 3.9 o superior. Solo usa la biblioteca estándar.
"""

import argparse
import json
import os
import re
import sys
from pathlib import Path

# ---------------------------------------------------------------- Expresiones regulares

CLASS_HEADING = re.compile(r"^###\s+(_?[A-Z][A-Za-z0-9_]*)\s*$")
FUNC_HEADING = re.compile(r"^###\s+`([^`]+)`\s*$")
METHOD_HEADING = re.compile(r"^####\s+`([A-Za-z_][A-Za-z0-9_]*)\.([A-Za-z_][A-Za-z0-9_]*)`\s*$")
MODULE_LINE = re.compile(r"Módulo\s+`([^`]+)`")
SOURCE_LINK = re.compile(r"\[Código(?: fuente)?\]\(([^)]+?)#L(\d+)\)")
SIGNATURE_LINE = re.compile(r"^`([^`]+\([^`]*\))`")
RETURNS_LINE = re.compile(r"\*\*Devuelve\*\*\s*(.+)")
ERRORS_LINE = re.compile(r"\*\*Errores[^*]*\*\*\s*(.+)")
CODE_BLOCK = re.compile(r"```(\w*)\n(.*?)```", re.DOTALL)
MD_LINK = re.compile(r"\[([^\]]+)\]\(([^)]*)\)")
SEPARATOR_ROW = re.compile(r"^\|?[\s:\-|]+\|?$")


# ---------------------------------------------------------------- Utilidades de texto

def clean(text):
    """Quita enlaces markdown y negritas; deja el texto legible."""
    text = MD_LINK.sub(r"\1", text)
    text = text.replace("**", "").replace("`", "")
    return text.strip()


def strip_ticks(text):
    return text.strip().strip("`").strip()


def first_paragraph(body):
    """Primer párrafo de la ficha: la descripción."""
    para = []
    for line in body:
        s = line.strip()
        if not s:
            if para:
                break
            continue
        is_special = (
            s.startswith(("|", "```", "**", "#"))
            or MODULE_LINE.search(s)
            or SIGNATURE_LINE.match(s)
        )
        if is_special:
            if para:
                break
            continue
        para.append(s)
    return clean(" ".join(para))


def find_signature(body):
    for line in body:
        m = SIGNATURE_LINE.match(line.strip())
        if m:
            return m.group(1)
    return None


def find_table(body):
    """Devuelve (cabecera, filas) de la primera tabla markdown de la ficha."""
    rows = []
    started = False
    for line in body:
        s = line.strip()
        if s.startswith("|"):
            started = True
            rows.append(s)
        elif started:
            break
    if not rows:
        return None, []
    cells = [split_row(r) for r in rows if not SEPARATOR_ROW.match(r)]
    if not cells:
        return None, []
    return cells[0], cells[1:]


def split_row(row):
    return [c.strip() for c in row.strip().strip("|").split("|")]


def col_index(header, keywords):
    for i, h in enumerate(header):
        hl = h.lower()
        if any(k in hl for k in keywords):
            return i
    return None


def cell(row, index):
    if index is None or index >= len(row):
        return ""
    return row[index]


# ---------------------------------------------------------------- Extracción de fichas

def parse_table_fields(body):
    """Campos (clases) o parámetros (funciones) desde la tabla de la ficha."""
    header, rows = find_table(body)
    if header is None:
        return []

    name_i = col_index(header, ["campo", "parámetro", "parametro", "argumento"])
    desc_i = col_index(header, ["descripción", "descripcion"])
    if desc_i is None:
        # Algunas tablas llaman "Uso" a la descripción
        desc_i = col_index(header, ["uso"])
    req_i = col_index(header, ["obligatorio"])
    type_i = col_index(header, ["formato", "tipo"])
    default_i = col_index(header, ["valor por defecto", "por defecto"])

    fields = []
    for row in rows:
        name = strip_ticks(cell(row, name_i))
        if not name:
            continue

        type_text = clean(cell(row, type_i))
        # Si la descripción está en la misma columna que el tipo, es el caso de
        # las funciones: "Tipo o uso" = "str · descripción"
        desc_text = clean(cell(row, desc_i)) if desc_i != type_i else ""
        if " · " in type_text:
            type_text, extra = type_text.split(" · ", 1)
            if not desc_text:
                desc_text = extra
        type_text = strip_ticks(type_text)

        default_text = strip_ticks(cell(row, default_i))
        if req_i is not None:
            required = cell(row, req_i).strip().lower().startswith(("sí", "si"))
        else:
            required = default_text.lower() == "obligatorio"

        if default_text.lower() in ("obligatorio", "—", "-", ""):
            default = None
        else:
            default = default_text

        fields.append({
            "name": name,
            "type": type_text or None,
            "required": required,
            "default": default,
            "description": desc_text,
        })
    return fields


def parse_example(body):
    text = "\n".join(body)
    m = CODE_BLOCK.search(text)
    if not m:
        return None
    return {"language": m.group(1) or "text", "code": m.group(2).rstrip()}


def parse_source(body, docs_dir, project_dir):
    text = "\n".join(body)
    m = SOURCE_LINK.search(text)
    if not m:
        return None
    target = os.path.normpath(os.path.join(docs_dir, m.group(1)))
    rel = os.path.relpath(target, project_dir).replace("\\", "/")
    return {"file": rel, "line": int(m.group(2))}


def parse_common(body, docs_dir, project_dir):
    text = "\n".join(body)
    returns = RETURNS_LINE.search(text)
    errors = ERRORS_LINE.search(text)
    module = MODULE_LINE.search(text)
    return {
        "description": first_paragraph(body),
        "module": module.group(1) if module else None,
        "source": parse_source(body, docs_dir, project_dir),
        "returns": clean(strip_ticks(returns.group(1))) if returns else None,
        "errors": clean(errors.group(1)) if errors else None,
        "example": parse_example(body),
        "parameters": parse_table_fields(body),
    }


def split_items(lines, kind):
    """Divide el documento en fichas: clases/funciones (###) y métodos (####).

    Solo se procesa lo que está después de '## Fichas...'.
    """
    items = []
    current = None
    in_fichas = False

    for line in lines:
        if line.startswith("## "):
            in_fichas = line.strip().startswith("## Fichas")
            current = None
            continue
        if not in_fichas:
            continue

        if line.startswith("#### "):
            m = METHOD_HEADING.match(line.strip())
            if m:
                current = {"kind": "method", "owner": m.group(1), "name": m.group(2), "body": []}
                items.append(current)
            else:
                current = None
            continue

        if line.startswith("### "):
            current = None
            if kind == "classes":
                m = CLASS_HEADING.match(line.strip())
                if m:
                    current = {"kind": "class", "name": m.group(1), "body": []}
            else:
                m = FUNC_HEADING.match(line.strip())
                if m:
                    current = {"kind": "function", "name": m.group(1), "body": []}
            if current is not None:
                items.append(current)
            continue

        if current is not None:
            current["body"].append(line)

    return items


# ---------------------------------------------------------------- Construcción del JSON

def document_title(lines):
    for line in lines:
        if line.startswith("# "):
            return line[2:].strip().lower()
    return ""


def build_classes(items, docs_dir, project_dir, warnings):
    classes = {}
    result = []
    for item in items:
        if item["kind"] != "class":
            continue
        common = parse_common(item["body"], docs_dir, project_dir)
        entry = {
            "name": item["name"],
            "module": common["module"],
            "private": item["name"].startswith("_"),
            "description": common["description"],
            "source": common["source"],
            "fields": common["parameters"],
            "example": common["example"],
            "methods": [],
        }
        if not common["module"]:
            warnings.append(f"Clase {item['name']}: sin línea 'Módulo'.")
        if not common["source"]:
            warnings.append(f"Clase {item['name']}: sin enlace al código fuente.")
        if item["name"] in classes:
            warnings.append(f"Clase {item['name']} duplicada.")
        classes[item["name"]] = entry
        result.append(entry)

    for item in items:
        if item["kind"] != "method":
            continue
        owner = classes.get(item["owner"])
        if owner is None:
            warnings.append(f"Método {item['owner']}.{item['name']}: su clase no existe en la documentación.")
            continue
        common = parse_common(item["body"], docs_dir, project_dir)
        owner["methods"].append({
            "name": item["name"],
            "signature": find_signature(item["body"]),
            "description": common["description"],
            "parameters": common["parameters"],
            "returns": common["returns"],
            "source": common["source"],
        })
    return result


def build_functions(items, docs_dir, project_dir, internal, warnings):
    result = []
    seen = set()
    for item in items:
        if item["kind"] != "function":
            continue
        full_name = item["name"]
        if full_name in seen:
            warnings.append(f"Función {full_name} duplicada.")
        seen.add(full_name)

        common = parse_common(item["body"], docs_dir, project_dir)
        signature = find_signature(item["body"])

        if internal:
            module, _, short = full_name.rpartition(".")
            entry = {
                "name": full_name,
                "short_name": short,
                "module": module or common["module"],
                "private": short.startswith("_"),
                "signature": signature,
                "description": common["description"],
                "parameters": common["parameters"],
                "returns": common["returns"],
                "errors": common["errors"],
                "source": common["source"],
                "example": common["example"],
            }
        else:
            entry = {
                "name": full_name,
                "short_name": full_name,
                "module": common["module"],
                "private": full_name.startswith("_"),
                "signature": signature,
                "description": common["description"],
                "parameters": common["parameters"],
                "returns": common["returns"],
                "errors": common["errors"],
                "source": common["source"],
                "example": common["example"],
            }

        if not signature:
            warnings.append(f"Función {full_name}: sin firma en la documentación.")
        if not common["source"]:
            warnings.append(f"Función {full_name}: sin enlace al código fuente.")
        result.append(entry)
    return result


# ---------------------------------------------------------------- Programa principal

def main(argv=None):
    parser = argparse.ArgumentParser(description="Genera renpy-api-game.json desde la documentación markdown.")
    parser.add_argument("--project", default=".", help="Raíz del proyecto del juego (por defecto, el directorio actual).")
    parser.add_argument("--docs", default="docs/api", help="Carpeta de los .md, relativa a la raíz del proyecto.")
    parser.add_argument("--out", default="renpy-api-game.json", help="Fichero JSON de salida, relativo a la raíz del proyecto.")
    args = parser.parse_args(argv)

    project_dir = Path(args.project).resolve()
    docs_dir = (project_dir / args.docs).resolve()
    out_path = (project_dir / args.out).resolve()

    if not docs_dir.is_dir():
        print(f"ERROR: no existe la carpeta de documentación: {docs_dir}", file=sys.stderr)
        return 1

    md_files = sorted(docs_dir.glob("*.md"))
    if not md_files:
        print(f"ERROR: no hay ficheros .md en {docs_dir}", file=sys.stderr)
        return 1

    warnings = []
    classes = []
    functions = []
    internal_functions = []

    for md in md_files:
        text = md.read_text(encoding="utf-8-sig")
        lines = text.splitlines()
        title = document_title(lines)
        has_classes = any(l.strip().startswith("## Fichas de clase") for l in lines)
        has_functions = any(l.strip().startswith("## Fichas de funciones") for l in lines)

        if has_classes:
            items = split_items(lines, "classes")
            classes.extend(build_classes(items, md.parent, project_dir, warnings))
            print(f"  {md.name}: {len(classes)} clases en total hasta ahora")
        elif has_functions:
            internal = "interna" in title
            items = split_items(lines, "functions")
            built = build_functions(items, md.parent, project_dir, internal, warnings)
            if internal:
                internal_functions.extend(built)
            else:
                functions.extend(built)
            print(f"  {md.name}: {len(built)} {'internas' if internal else 'públicas'}")
        else:
            warnings.append(f"{md.name}: no se reconoce la estructura (falta '## Fichas...'). Se ignora.")

    data = {
        "generator": "build_game_api.py",
        "format_version": 1,
        "classes": classes,
        "functions": functions,
        "internal_functions": internal_functions,
    }

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"Escrito: {out_path}")
    print(f"  clases: {len(classes)}  funciones públicas: {len(functions)}  funciones internas: {len(internal_functions)}")
    if warnings:
        print(f"Avisos ({len(warnings)}):")
        for w in warnings:
            print(f"  - {w}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
