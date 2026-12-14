package suwayomi.tachidesk.server.fork

/**
 * Fork-only: adjust the Chromium flags KCEF starts with, without a rebuild. Both settings are comma separated:
 * `-Dsuwayomi.fork.cefArgsRemove=--disable-gpu` drops a default flag (matched by name, whatever its value) and
 * `-Dsuwayomi.fork.cefArgsAdd=--use-angle=swiftshader,--enable-unsafe-swiftshader` appends flags. Unset, the defaults
 * are kept. Added for Cloudflare's Turnstile, which rejects KCEF without WebGL (`--disable-gpu`).
 */
object ForkCefArgs {
    const val REMOVE_PROPERTY = "suwayomi.fork.cefArgsRemove"
    const val ADD_PROPERTY = "suwayomi.fork.cefArgsAdd"

    fun fromProperties(defaults: List<String>): List<String> =
        apply(defaults, System.getProperty(REMOVE_PROPERTY), System.getProperty(ADD_PROPERTY))

    fun apply(
        defaults: List<String>,
        remove: String?,
        add: String?,
    ): List<String> {
        val removed = split(remove).toSet()
        return defaults.filterNot { it.substringBefore('=') in removed } + split(add)
    }

    private fun split(value: String?): List<String> =
        value
            .orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
