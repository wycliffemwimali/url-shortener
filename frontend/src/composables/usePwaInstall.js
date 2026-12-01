import { onUnmounted, ref, shallowRef } from 'vue'

export function usePwaInstall() {
  const prompt = shallowRef(null)
  const standalone = window.matchMedia?.('(display-mode: standalone)')
  const installed = ref(Boolean(standalone?.matches || navigator.standalone))
  const busy = ref(false)
  const helpVisible = ref(false)
  const message = ref('')
  const secure = window.isSecureContext

  function capture(event) {
    event.preventDefault()
    prompt.value = event
    installed.value = false
  }
  function onInstalled() {
    installed.value = true
    prompt.value = null
    helpVisible.value = false
    message.value = 'Little Link is installed. Open it from your apps or home screen.'
  }
  function onDisplayChange(event) {
    if (event.matches) onInstalled()
  }
  async function install() {
    if (!prompt.value) { helpVisible.value = true; return }
    const event = prompt.value
    prompt.value = null
    busy.value = true
    try {
      await event.prompt()
      const choice = await event.userChoice
      if (choice.outcome !== 'accepted') {
        message.value = 'Installation was cancelled. You can install later from your browser menu.'
        helpVisible.value = true
      }
    } catch {
      message.value = 'The install prompt could not open. Try your browser’s install menu.'
      helpVisible.value = true
    } finally { busy.value = false }
  }

  // Listen during setup, before mounted hooks, to capture early browser prompts.
  window.addEventListener('beforeinstallprompt', capture)
  window.addEventListener('appinstalled', onInstalled)
  standalone?.addEventListener('change', onDisplayChange)
  onUnmounted(() => {
    window.removeEventListener('beforeinstallprompt', capture)
    window.removeEventListener('appinstalled', onInstalled)
    standalone?.removeEventListener('change', onDisplayChange)
  })
  return { prompt, installed, busy, helpVisible, message, secure, install }
}
