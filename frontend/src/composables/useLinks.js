import { onMounted, onUnmounted, ref, watch } from 'vue'
import { linksApi } from '../services/links'

export function useLinks(online) {
  const links = ref([])
  const pagination = ref({ page: 0, size: 5, totalElements: 0, totalPages: 0, hasNext: false })
  const query = ref('')
  const sort = ref('createdAt,desc')
  const fieldErrors = ref({})
  const correlationId = ref('')
  const loading = ref(false)
  const creating = ref(false)
  const error = ref('')
  const createError = ref('')
  const createdLink = ref(null)
  let controller
  let pendingCreation

  async function load(page = 0) {
    controller?.abort()
    controller = new AbortController()
    const current = controller
    if (!online.value) { loading.value = false; return }
    loading.value = true
    error.value = ''
    try {
      const result = await linksApi.list({ page, q: query.value, sort: sort.value }, current.signal)
      if (current !== controller || current.signal.aborted) return
      links.value = result.data
      pagination.value = result.pagination
    } catch (failure) {
      if (current === controller && failure.name !== 'AbortError') error.value = failure.message
    } finally {
      if (current === controller) loading.value = false
    }
  }

  async function create(url) {
    if (creating.value || !online.value) return
    creating.value = true
    createError.value = ''
    fieldErrors.value = {}
    correlationId.value = ''
    createdLink.value = null
    const originalUrl = url.trim()
    try {
      // A failed response may hide a committed write. Retain the key until success.
      if (pendingCreation?.originalUrl !== originalUrl) {
        pendingCreation = { originalUrl, key: crypto.randomUUID() }
      }
      createdLink.value = await linksApi.create(originalUrl, pendingCreation.key)
      pendingCreation = null
      query.value = ''
      await load(0)
    } catch (failure) {
      createError.value = failure.message
      fieldErrors.value = failure.fieldErrors || {}
      correlationId.value = failure.correlationId || ''
    } finally { creating.value = false }
  }

  function changeSort(value) { sort.value = value; return load(0) }
  function search(value) { query.value = value.trim(); return load(0) }
  watch(online, (value) => {
    if (value) load(pagination.value.page)
    else { controller?.abort(); loading.value = false }
  })
  onMounted(() => load())
  onUnmounted(() => controller?.abort())
  return { links, pagination, query, sort, changeSort, fieldErrors, correlationId, loading, creating, error, createError, createdLink, load, create, search }
}
