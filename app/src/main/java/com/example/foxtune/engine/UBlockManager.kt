package com.example.foxtune.engine

import androidx.annotation.MainThread
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController

/** One add-on per Gecko profile. Firefox verifies the signature before asking for permissions. */
@MainThread
class UBlockManager(private val controller: WebExtensionController) :
    WebExtensionController.PromptDelegate, WebExtensionController.AddonManagerDelegate {
    companion object {
        const val ID = "uBlock0@raymondhill.net"
        private const val SOURCE = "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
    }

    data class Request(val update: Boolean, val permissions: List<String>, val respond: (Boolean) -> Unit)
    var request by mutableStateOf<Request?>(null)
        private set
    var busy by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var checked by mutableStateOf(false)
        private set
    private var installed by mutableStateOf<WebExtension?>(null)
    val version get() = installed?.metaData?.version
    val enabled get() = installed?.metaData?.enabled == true
    private var installing = false
    private var updating = false
    private var declined = false

    init {
        controller.setPromptDelegate(this)
        controller.setAddonManagerDelegate(this)
        refresh()
    }

    fun refresh() {
        if (busy != null) return
        busy = "Checking extension…"
        controller.list().accept({ list ->
            installed = list?.firstOrNull { it.id == ID }
            checked = true
            busy = null
            message = null
        }, { failure("check the extension", it) })
    }

    fun install() {
        if (!checked || installed != null || busy != null) return
        installing = true
        change("Downloading from Mozilla…", "install uBlock Origin") { controller.install(SOURCE) }
    }

    fun setEnabled(enable: Boolean) {
        val addon = installed ?: return
        if (busy != null) return
        change("Changing extension settings…", "change extension settings") {
            if (enable) controller.enable(addon, WebExtensionController.EnableSource.USER)
            else controller.disable(addon, WebExtensionController.EnableSource.USER)
        }
    }

    fun update() {
        val addon = installed ?: return
        if (busy != null) return
        updating = true
        change("Checking for updates…", "update uBlock Origin") { controller.update(addon) }
    }

    fun remove() {
        val addon = installed ?: return
        if (busy != null) return
        busy = "Removing…"
        message = null
        controller.uninstall(addon).accept({
            installed = null
            busy = null
            message = "Extension removed."
        }, { failure("remove the extension", it) })
    }

    private fun change(label: String, action: String, run: () -> GeckoResult<WebExtension>) {
        busy = label
        message = null
        declined = false
        run().accept({ addon ->
            message = when {
                addon == null && updating -> "No newer version was offered."
                addon?.id != ID -> "Mozilla returned an unexpected extension."
                else -> {
                    installed = addon
                    if (installing) "The first page may take longer while filters load. Reload any open pages."
                    else "Reload open pages to apply changes."
                }
            }
            finish()
        }, { failure(action, it) })
    }

    private fun finish() {
        installing = false
        updating = false
        request = null
        busy = null
    }

    private fun failure(action: String, error: Throwable?) {
        val code = (error as? WebExtension.InstallException)?.code?.let { " (code $it)" }.orEmpty()
        message = if (declined) "Permission request cancelled."
        else "Couldn’t $action$code. Check your connection and try again."
        declined = false
        finish()
    }

    override fun onInstallPromptRequest(
        extension: WebExtension, permissions: Array<String>, origins: Array<String>,
        dataCollectionPermissions: Array<String>,
    ): GeckoResult<WebExtension.PermissionPromptResponse> {
        val result = GeckoResult<WebExtension.PermissionPromptResponse>()
        fun respond(grant: Boolean) {
            result.complete(WebExtension.PermissionPromptResponse(grant, false, false))
        }
        if (extension.id != ID || !installing || request != null) {
            respond(false)
        } else {
            ask(false, permissions + origins + dataCollectionPermissions, ::respond)
        }
        return result
    }

    override fun onUpdatePrompt(
        extension: WebExtension, newPermissions: Array<String>, newOrigins: Array<String>,
        newDataCollectionPermissions: Array<String>,
    ): GeckoResult<AllowOrDeny> {
        if (extension.id != ID || !updating || request != null) return GeckoResult.deny()
        val result = GeckoResult<AllowOrDeny>()
        ask(true, newPermissions + newOrigins + newDataCollectionPermissions) { allow ->
            result.complete(if (allow) AllowOrDeny.ALLOW else AllowOrDeny.DENY)
        }
        return result
    }

    private fun ask(update: Boolean, permissions: Array<String>, respond: (Boolean) -> Unit) {
        lateinit var pending: Request
        pending = Request(update, permissions.distinct()) { allow ->
            if (request === pending) {
                request = null
                declined = !allow
                respond(allow)
            }
        }
        request = pending
    }

    override fun onDisabled(extension: WebExtension) = changed(extension)
    override fun onEnabled(extension: WebExtension) = changed(extension)
    override fun onReady(extension: WebExtension) = changed(extension)
    override fun onUninstalled(extension: WebExtension) {
        if (extension.id == ID) installed = null
    }
    private fun changed(extension: WebExtension) {
        if (extension.id == ID) installed = extension
    }
}
