<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'

import { errorMessage, skinApi, type GalleryState, type SkinSummary } from '@/api'

const state = ref<GalleryState>({ items: [], activeSkin: '', enabled: true, diyEnabled: false })

// Halo 控制台的插件设置页用 ?tab=<分组名> 切换标签，basic 即「基础设置」。
// 直接落到基础设置，省得用户还要再点一次标签。
const settingsUrl = '/console/plugins/zb-auth-skins?tab=basic'
const loading = ref(true)
const busy = ref('')
const message = ref('')
const failure = ref('')

const importOpen = ref(false)
const importText = ref('')
const importBusy = ref(false)

const editSkin = ref<SkinSummary | null>(null)
const editText = ref('')
const editBusy = ref(false)
const editReadOnly = ref(false)

const activeSkin = computed(() => state.value.items.find((item) => item.active))

function previewUrl(skin: SkinSummary) {
  return `${skin.previewUrl}?diy=${skin.active ? 'true' : 'false'}&t=${skin.name}`
}

function notify(text: string) {
  message.value = text
  failure.value = ''
  window.setTimeout(() => {
    if (message.value === text) {
      message.value = ''
    }
  }, 3200)
}

function fail(error: unknown) {
  failure.value = errorMessage(error)
  message.value = ''
}

async function load() {
  loading.value = true
  try {
    state.value = await skinApi.gallery()
  } catch (error) {
    fail(error)
  } finally {
    loading.value = false
  }
}

async function apply(skin: SkinSummary) {
  busy.value = skin.name
  try {
    await skinApi.activate(skin.name)
    notify(`已应用「${skin.displayName}」`)
    await load()
  } catch (error) {
    fail(error)
  } finally {
    busy.value = ''
  }
}

async function duplicate(skin: SkinSummary) {
  busy.value = skin.name
  try {
    await skinApi.duplicate(skin.name, `${skin.displayName} 副本`)
    notify('已复制为新套装，可直接编辑')
    await load()
  } catch (error) {
    fail(error)
  } finally {
    busy.value = ''
  }
}

async function remove(skin: SkinSummary) {
  if (!window.confirm(`确定删除套装「${skin.displayName}」？此操作不可撤销。`)) {
    return
  }
  busy.value = skin.name
  try {
    await skinApi.remove(skin.name)
    notify('已删除')
    await load()
  } catch (error) {
    fail(error)
  } finally {
    busy.value = ''
  }
}

async function exportSkin(skin: SkinSummary) {
  busy.value = skin.name
  try {
    const document = await skinApi.exportSkin(skin.name)
    const blob = new Blob([JSON.stringify(document, null, 2)], { type: 'application/json' })
    const link = document.createElement('a')
    link.href = URL.createObjectURL(blob)
    link.download = `${skin.name}.auth-skin.json`
    link.click()
    URL.revokeObjectURL(link.href)
    notify('已导出套装 JSON')
  } catch (error) {
    fail(error)
  } finally {
    busy.value = ''
  }
}

async function openEdit(skin: SkinSummary) {
  editSkin.value = skin
  editReadOnly.value = skin.builtIn
  editText.value = '正在读取…'
  try {
    const document = await skinApi.exportSkin(skin.name)
    editText.value = JSON.stringify(document.spec, null, 2)
  } catch (error) {
    fail(error)
    editSkin.value = null
  }
}

async function submitEdit() {
  if (!editSkin.value) {
    return
  }
  editBusy.value = true
  try {
    const spec = JSON.parse(editText.value)
    await skinApi.update(editSkin.value.name, { spec })
    notify('已保存套装')
    editSkin.value = null
    await load()
  } catch (error) {
    fail(error)
  } finally {
    editBusy.value = false
  }
}

async function submitImport() {
  importBusy.value = true
  try {
    const document = JSON.parse(importText.value)
    await skinApi.importSkin(document)
    importOpen.value = false
    importText.value = ''
    notify('已导入套装')
    await load()
  } catch (error) {
    fail(error)
  } finally {
    importBusy.value = false
  }
}

function readImportFile(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) {
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    importText.value = String(reader.result ?? '')
  }
  reader.readAsText(file)
}

onMounted(load)
</script>

<template>
  <div class="as-page">
    <header class="as-header">
      <div class="as-heading">
        <p class="as-eyebrow">外观</p>
        <h1>登录注册美化</h1>
        <p class="as-desc">
          为登录、注册、找回密码与两步验证页面一键换装。套装基于 Halo 原生表单渲染，只改变外观，不会影响登录流程；复制后可自由改造，也能导出分享给其他站点。
        </p>
      </div>
      <div class="as-actions">
        <span class="as-active">
          当前套装：<strong>{{ activeSkin?.displayName || state.activeSkin || '未设置' }}</strong>
        </span>
        <button class="as-btn" type="button" @click="load">刷新</button>
        <button class="as-btn as-btn-primary" type="button" @click="importOpen = true">
          导入套装
        </button>
        <a class="as-btn" :href="settingsUrl" target="_blank" rel="noreferrer">
          插件设置
        </a>
      </div>
    </header>

    <p v-if="!state.enabled" class="as-note as-note-warn">
      换装当前已关闭，页面不会生效。可在「插件设置 → 基础设置」中重新开启。
    </p>
    <p v-if="state.diyEnabled" class="as-note as-note-ok">
      DIY 微调已开启：当前套装上叠加了「插件设置 → DIY 微调」里填过的配色与排版。
    </p>
    <p v-if="message" class="as-note as-note-ok">{{ message }}</p>
    <p v-if="failure" class="as-note as-note-error">{{ failure }}</p>

    <div v-if="loading" class="as-empty">正在加载套装…</div>
    <div v-else-if="!state.items.length" class="as-empty">
      还没有套装可用，试试重新加载或导入一份套装 JSON。
    </div>

    <div v-else class="as-grid">
      <article
        v-for="skin in state.items"
        :key="skin.name"
        class="as-card"
        :class="{ 'is-active': skin.active }"
      >
        <div class="as-preview">
          <iframe :src="previewUrl(skin)" loading="lazy" scrolling="no" tabindex="-1"></iframe>
          <span v-if="skin.active" class="as-badge">使用中</span>
        </div>
        <div class="as-body">
          <h2>
            {{ skin.displayName }}
            <small v-if="skin.builtIn">内置</small>
            <small v-else>自定义</small>
          </h2>
          <p>{{ skin.description || '这个套装还没有描述。' }}</p>
          <ul v-if="skin.tags?.length" class="as-tags">
            <li v-for="tag in skin.tags" :key="tag">{{ tag }}</li>
          </ul>
        </div>
        <div class="as-footer">
          <button
            class="as-btn as-btn-primary"
            type="button"
            :disabled="skin.active || busy === skin.name"
            @click="apply(skin)"
          >
            {{ skin.active ? '已应用' : '应用' }}
          </button>
          <button class="as-btn" type="button" @click="duplicate(skin)">复制</button>
          <button class="as-btn" type="button" @click="openEdit(skin)">
            {{ skin.builtIn ? '查看' : '编辑' }}
          </button>
          <button class="as-btn" type="button" @click="exportSkin(skin)">导出</button>
          <button
            v-if="!skin.builtIn"
            class="as-btn as-btn-danger"
            type="button"
            @click="remove(skin)"
          >
            删除
          </button>
        </div>
      </article>
    </div>

    <div v-if="importOpen" class="as-modal" @click.self="importOpen = false">
      <div class="as-modal-inner">
        <h3>导入套装</h3>
        <p class="as-hint">
          粘贴导出的套装 JSON（或只粘贴 spec 对象）。导入后会生成本地副本，可继续编辑。
        </p>
        <label class="as-file">
          <input type="file" accept="application/json,.json" @change="readImportFile" />
          <span>从文件选择…</span>
        </label>
        <textarea
          v-model="importText"
          class="as-textarea"
          spellcheck="false"
          placeholder="{ &quot;spec&quot;: { &quot;displayName&quot;: &quot;我的套装&quot;, &quot;tokens&quot;: { &quot;primary&quot;: &quot;#0ea5e9&quot; } } }"
        ></textarea>
        <div class="as-modal-footer">
          <button class="as-btn" type="button" @click="importOpen = false">取消</button>
          <button
            class="as-btn as-btn-primary"
            type="button"
            :disabled="importBusy || !importText.trim()"
            @click="submitImport"
          >
            {{ importBusy ? '导入中…' : '导入' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="editSkin" class="as-modal" @click.self="editSkin = null">
      <div class="as-modal-inner as-modal-wide">
        <h3>
          {{ editReadOnly ? '查看套装' : '编辑套装' }} · {{ editSkin.displayName }}
        </h3>
        <p v-if="editReadOnly" class="as-hint">
          内置套装为只读。点击「复制」生成一份自定义副本后即可修改颜色、文案与 CSS。
        </p>
        <p v-else class="as-hint">
          直接编辑 spec：<code>tokens</code> 是设计变量，<code>content</code> 是文案，<code>css</code>
          会追加在套装样式之后。保存后刷新登录页即可看到效果。
        </p>
        <textarea v-model="editText" class="as-textarea as-textarea-tall" spellcheck="false"></textarea>
        <div class="as-modal-footer">
          <button class="as-btn" type="button" @click="editSkin = null">关闭</button>
          <button
            v-if="!editReadOnly"
            class="as-btn as-btn-primary"
            type="button"
            :disabled="editBusy"
            @click="submitEdit"
          >
            {{ editBusy ? '保存中…' : '保存' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.as-page {
  --as-fg: #1f2937;
  --as-strong: #0f172a;
  --as-muted: #64748b;
  --as-line: #e2e8f0;
  --as-line-strong: #cbd5e1;
  --as-surface: #ffffff;
  --as-fill: #f8fafc;
  --as-accent: #0f766e;
  --as-danger: #b91c1c;
  --as-danger-line: #fecaca;
  --as-danger-fill: #fef2f2;
  --as-warn: #92400e;
  --as-warn-fill: #fffbeb;
  --as-ok-fill: #ecfdf5;
  padding: 1.5rem;
  color: var(--as-fg);
}

.as-header {
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 1.25rem;
}

.as-eyebrow {
  margin: 0 0 0.35rem;
  font-size: 0.75rem;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--as-muted);
}

.as-heading h1 {
  margin: 0 0 0.5rem;
  font-size: 1.5rem;
  font-weight: 700;
}

.as-desc {
  margin: 0;
  max-width: 46rem;
  font-size: 0.85rem;
  line-height: 1.7;
  color: var(--as-muted);
}

.as-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  align-items: center;
}

.as-active {
  margin-right: 0.25rem;
  font-size: 0.8rem;
  color: var(--as-muted);
}

.as-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.35rem;
  height: 2rem;
  padding: 0 0.85rem;
  border: 1px solid var(--as-line);
  border-radius: 8px;
  background: var(--as-surface);
  color: var(--as-fg);
  font-size: 0.8rem;
  text-decoration: none;
  cursor: pointer;
  transition: all 0.15s ease;
}

.as-btn:hover {
  border-color: var(--as-line-strong);
  background: var(--as-fill);
}

.as-btn:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.as-btn-primary {
  border-color: var(--as-strong);
  background: var(--as-strong);
  color: var(--as-surface);
}

.as-btn-primary:hover {
  background: var(--as-strong);
  border-color: var(--as-strong);
  filter: brightness(1.15);
}

.as-btn-danger {
  border-color: var(--as-danger-line);
  color: var(--as-danger);
}

.as-btn-danger:hover {
  background: var(--as-danger-fill);
}

.as-note {
  margin: 0 0 1rem;
  padding: 0.6rem 0.85rem;
  border-radius: 8px;
  font-size: 0.8rem;
}

.as-note-warn {
  background: var(--as-surface)beb;
  color: var(--as-warn);
}

.as-note-ok {
  background: var(--as-ok-fill);
  color: var(--as-accent);
}

.as-note-error {
  background: var(--as-danger-fill);
  color: var(--as-danger);
}

.as-empty {
  padding: 4rem 1rem;
  text-align: center;
  color: var(--as-muted);
  font-size: 0.85rem;
}

.as-grid {
  display: grid;
  gap: 1.1rem;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
}

.as-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid var(--as-line);
  border-radius: 14px;
  background: var(--as-surface);
  transition: box-shadow 0.18s ease, border-color 0.18s ease;
}

.as-card:hover {
  border-color: var(--as-line-strong);
  box-shadow: 0 18px 40px -28px rgba(0, 0, 0, 0.35);
}

.as-card.is-active {
  border-color: var(--as-accent);
  box-shadow: 0 0 0 1px var(--as-accent) inset;
}

.as-preview {
  position: relative;
  overflow: hidden;
  aspect-ratio: 16 / 11;
  background: var(--as-fill);
  border-bottom: 1px solid var(--as-line);
}

.as-preview iframe {
  background: #fff;
  position: absolute;
  top: 0;
  left: 0;
  width: 250%;
  height: 250%;
  border: 0;
  transform: scale(0.4);
  transform-origin: top left;
  pointer-events: none;
  background: var(--as-surface);
}

.as-badge {
  position: absolute;
  top: 0.55rem;
  left: 0.55rem;
  padding: 0.15rem 0.5rem;
  border-radius: 999px;
  background: var(--as-accent);
  color: var(--as-surface);
  font-size: 0.68rem;
  letter-spacing: 0.04em;
}

.as-body {
  flex: 1;
  padding: 0.9rem 1rem 0.4rem;
}

.as-body h2 {
  display: flex;
  align-items: center;
  gap: 0.4rem;
  margin: 0 0 0.35rem;
  font-size: 0.95rem;
  font-weight: 600;
}

.as-body h2 small {
  padding: 0.05rem 0.4rem;
  border-radius: 999px;
  background: var(--as-fill);
  color: var(--as-muted);
  font-size: 0.65rem;
  font-weight: 500;
}

.as-body p {
  margin: 0;
  font-size: 0.78rem;
  line-height: 1.65;
  color: var(--as-muted);
}

.as-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.3rem;
  margin: 0.6rem 0 0;
  padding: 0;
  list-style: none;
}

.as-tags li {
  padding: 0.1rem 0.45rem;
  border-radius: 6px;
  background: var(--as-fill);
  color: var(--as-muted);
  font-size: 0.68rem;
}

.as-footer {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  padding: 0.75rem 1rem 0.9rem;
}

.as-modal {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.5rem;
  background: rgba(0, 0, 0, 0.35);
}

.as-modal-inner {
  width: 100%;
  max-width: 34rem;
  max-height: 86vh;
  overflow: auto;
  padding: 1.25rem;
  border-radius: 14px;
  background: var(--as-surface);
  box-shadow: 0 40px 90px -40px rgba(15, 23, 42, 0.6);
}

.as-modal-wide {
  max-width: 46rem;
}

.as-modal-inner h3 {
  margin: 0 0 0.5rem;
  font-size: 1rem;
  font-weight: 600;
}

.as-hint {
  margin: 0 0 0.75rem;
  font-size: 0.78rem;
  line-height: 1.65;
  color: var(--as-muted);
}

.as-hint code {
  padding: 0.05rem 0.25rem;
  border-radius: 4px;
  background: var(--as-fill);
  font-size: 0.9em;
}

.as-file {
  position: relative;
  display: inline-flex;
  margin-bottom: 0.6rem;
  padding: 0.3rem 0.7rem;
  border: 1px dashed var(--as-line-strong);
  border-radius: 8px;
  color: var(--as-muted);
  font-size: 0.75rem;
  cursor: pointer;
}

.as-file input {
  position: absolute;
  inset: 0;
  opacity: 0;
  cursor: pointer;
}

.as-textarea {
  width: 100%;
  min-height: 13rem;
  padding: 0.75rem;
  border: 1px solid var(--as-line);
  border-radius: 10px;
  background: var(--as-fill);
  color: var(--as-strong);
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 0.76rem;
  line-height: 1.6;
  resize: vertical;
}

.as-textarea-tall {
  min-height: 22rem;
}

.as-modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 0.85rem;
}

/* Dark console: Halo switches [data-theme=dark] (older builds use .dark). */
:global([data-theme='dark'] .as-page),
:global(.dark .as-page) {
  --as-fg: #e2e8f0;
  --as-strong: #f8fafc;
  --as-muted: #94a3b8;
  --as-line: #263244;
  --as-line-strong: #334155;
  --as-surface: #111827;
  --as-fill: #0b1220;
  --as-accent: #2dd4bf;
  --as-danger: #fca5a5;
  --as-danger-line: #4b1f22;
  --as-danger-fill: #2a1113;
  --as-warn: #fbbf24;
  --as-warn-fill: #2a2113;
  --as-ok-fill: #0d2a20;
}

/* Fallback for consoles that follow the OS scheme without a data-theme attribute. */
@media (prefers-color-scheme: dark) {
  :global(html:not([data-theme='light']) .as-page) {
    --as-fg: #e2e8f0;
    --as-strong: #f8fafc;
    --as-muted: #94a3b8;
    --as-line: #263244;
    --as-line-strong: #334155;
    --as-surface: #111827;
    --as-fill: #0b1220;
    --as-accent: #2dd4bf;
    --as-danger: #fca5a5;
    --as-danger-line: #4b1f22;
    --as-danger-fill: #2a1113;
    --as-warn: #fbbf24;
    --as-warn-fill: #2a2113;
    --as-ok-fill: #0d2a20;
  }
}
</style>
