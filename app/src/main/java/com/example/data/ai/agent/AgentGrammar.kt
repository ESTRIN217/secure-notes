package com.example.data.ai.agent

/**
 * Gramática GBNF del agente on-device (spec 051, RF-436, RF-437, RF-445, RNF-246). Es una cadena
 * determinista: la construye quien conoce las herramientas activas y se la pasa al motor, que ya
 * expone `llama_sampler_init_grammar`. No valida la sintaxis aquí: la valida llama.cpp al activarla
 * y un fallo se convierte en error de la app, no en terminación del proceso.
 */

private val NOMBRE_VALIDO = Regex("[A-Za-z0-9_]+")

// Los nombres de regla GBNF de llama.cpp no admiten '_': tool_call se parseaba como 'tool' y
// fallaba en '_call' (error real: "expecting newline or end"). Por eso van sin guion bajo.
private const val REGLA_FINAL =
    """finalanswer ::= "{" ws "\"final\":" ws string ws "}" ws"""

private const val REGLA_TOOL =
    """toolcall ::= "{" ws "\"tool\":" ws "{" ws "\"name\":" ws toolname "," ws "\"args\":" ws object ws "}" ws "}" ws"""

/** Reglas comunes, tomadas de la forma de `json.gbnf` de llama.cpp. */
private const val REGLAS_COMUNES = """
value ::= object | array | string | number | ("true" | "false" | "null") ws
object ::= "{" ws (string ":" ws value ("," ws string ":" ws value)*)? "}" ws
array ::= "[" ws (value ("," ws value)*)? "]" ws
string ::= "\"" ([^"\\\x7F\x00-\x1F] | "\\" (["\\bfnrt] | "u" [0-9a-fA-F]{4}))* "\"" ws
number ::= "-"? ([0-9] | [1-9] [0-9]{0,15}) ("." [0-9]+)? ([eE] [-+]? [0-9] [1-9]{0,15})? ws
ws ::= | " " | "\n" [ \t]{0,20}
"""

fun buildAgentGrammar(activeNames: List<String>): String {
    val nombres = activeNames.filter(NOMBRE_VALIDO::matches)
    val reglas = mutableListOf<String>()
    // Gemma/SentencePiece emite el primer corchete como token con espacio inicial: admitir `ws`
    // antes de la decisión evita que la gramática se quede sin ningún token válido en el paso 1.
    reglas.add("root ::= ws decision")
    reglas.add(if (nombres.isEmpty()) "decision ::= finalanswer" else "decision ::= toolcall | finalanswer")
    reglas.add(REGLA_FINAL)
    if (nombres.isNotEmpty()) {
        reglas.add(REGLA_TOOL)
        reglas.add("toolname ::= " + nombres.joinToString(" | ") { "\"$it\"" })
    }
    reglas.add(REGLAS_COMUNES.trim())
    return reglas.joinToString("\n")
}
