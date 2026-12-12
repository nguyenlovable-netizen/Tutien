# Sửa hình pixel trong sprites.py rồi chạy: python3 tools/gen_sprites.py
# Nó ghi lại app/src/main/java/com/tutien/game/Sprites.kt
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from sprites import PAL, SPRITES
out = ["package com.tutien.game", "", "object Sprites {", "    val pal: Map<Char, Int> = mapOf("]
out.append(",\n".join("        '%s' to 0xFF%s.toInt()" % (k, v[1:].upper()) for k, v in PAL.items()))
out.append("    )\n    val map: Map<String, Array<String>> = mapOf(")
out.append(",\n".join('        "%s" to arrayOf(\n%s\n        )' % (n, ",\n".join('            "%s"' % r for r in rows)) for n, rows in SPRITES.items()))
out.append("    )\n}")
open(os.path.join(os.path.dirname(__file__), "..", "app/src/main/java/com/tutien/game/Sprites.kt"), "w").write("\n".join(out) + "\n")
print("ok")
