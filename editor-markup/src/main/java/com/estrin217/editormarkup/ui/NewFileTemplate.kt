package com.estrin217.editormarkup.ui

import com.estrin217.editormarkup.syntax.SupportedLanguage

/**
 * Contenido inicial de un archivo nuevo por lenguaje (spec 081, RF-949/RF-950).
 *
 * Vive aquí para que lo compartan el `MarkupEditorViewModel` (diálogo Nuevo del editor) y el
 * `CodeFileStore` (diálogo Nuevo de la vista Archivos de Main) sin duplicar las plantillas.
 */
object NewFileTemplate {

    fun initialContent(language: SupportedLanguage): String = when (language) {
        SupportedLanguage.KOTLIN -> "fun main() {\n    println(\"Hola Mundo desde Kotlin!\")\n}\n"
        SupportedLanguage.JAVA -> "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hola Mundo\");\n    }\n}\n"
        SupportedLanguage.JAVASCRIPT -> "// Script JavaScript\nconsole.log('Hola Mundo');\n"
        SupportedLanguage.TYPESCRIPT -> "// Script TypeScript\nconst saludo: string = 'Hola Mundo';\nconsole.log(saludo);\n"
        SupportedLanguage.HTML -> "<!DOCTYPE html>\n<html lang=\"es\">\n<head>\n    <meta charset=\"UTF-8\">\n    <title>Título</title>\n</head>\n<body>\n    <h1>Hola Mundo</h1>\n</body>\n</html>\n"
        SupportedLanguage.CSS -> "/* Estilos CSS */\nbody {\n    margin: 0;\n    font-family: sans-serif;\n    background-color: #f5f5f5;\n}\n"
        SupportedLanguage.XML -> "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<config>\n    <param name=\"version\">1.0</param>\n</config>\n"
        SupportedLanguage.SQL -> "-- Consulta SQL\nSELECT * FROM usuarios WHERE activo = 1;\n"
        SupportedLanguage.C -> "#include <stdio.h>\n\nint main() {\n    printf(\"Hola Mundo\\n\");\n    return 0;\n}\n"
        SupportedLanguage.CPP -> "#include <iostream>\n\nint main() {\n    std::cout << \"Hola Mundo\" << std::endl;\n    return 0;\n}\n"
        SupportedLanguage.CSHARP -> "using System;\n\nclass Program {\n    static void Main() {\n        Console.WriteLine(\"Hola Mundo\");\n    }\n}\n"
        SupportedLanguage.GO -> "package main\n\nimport \"fmt\"\n\nfunc main() {\n    fmt.Println(\"Hola Mundo\")\n}\n"
        SupportedLanguage.RUST -> "fn main() {\n    println!(\"Hola Mundo\");\n}\n"
        SupportedLanguage.SWIFT -> "import Foundation\n\nprint(\"Hola Mundo\")\n"
        SupportedLanguage.PHP -> "<?php\necho \"Hola Mundo\";\n"
        SupportedLanguage.RUBY -> "# Script Ruby\nputs \"Hola Mundo\"\n"
        SupportedLanguage.DART -> "void main() {\n    print('Hola Mundo');\n}\n"
        SupportedLanguage.LUA -> "-- Script Lua\nprint(\"Hola Mundo\")\n"
        SupportedLanguage.PYTHON -> "#!/usr/bin/env python3\n\ndef main():\n    print(\"Listo\")\n\nif __name__ == \"__main__\":\n    main()\n"
        SupportedLanguage.BASH -> "#!/usr/bin/env bash\n# Script de inicio\n\necho \"Hola Mundo\"\n"
        SupportedLanguage.JSON -> "{\n  \"name\": \"app\",\n  \"version\": \"1.0.0\"\n}\n"
        SupportedLanguage.YAML -> "# Configuración\nversion: \"1.0\"\nsettings:\n  enabled: true\n"
        SupportedLanguage.ENV -> "APP_ENV=development\nPORT=3000\nDEBUG=true\n"
        SupportedLanguage.INI_TOML -> "[general]\nenabled = true\ntimeout = 30\n"
        SupportedLanguage.MARKDOWN -> "# Documento\n\nDescripción del archivo de configuración o script.\n"
        SupportedLanguage.PLAIN_TEXT -> ""
    }
}
