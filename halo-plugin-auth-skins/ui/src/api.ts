import axios from 'axios'

const http = axios.create({
  baseURL: '/apis/authskins.halo.run/v1alpha1',
  withCredentials: true,
})

export interface SkinContent {
  brandName?: string
  logoUrl?: string
  badge?: string
  title?: string
  subtitle?: string
  panelTitle?: string
  panelText?: string
  footer?: string
}

export interface SkinSummary {
  name: string
  displayName: string
  description?: string
  author?: string
  layout: string
  tags: string[]
  builtIn: boolean
  active: boolean
  priority: number
  tokens: Record<string, string>
  content?: SkinContent
  previewUrl: string
}

export interface GalleryState {
  items: SkinSummary[]
  activeSkin: string
  enabled: boolean
  diyEnabled: boolean
}

export interface SkinDocument {
  apiVersion: string
  kind: string
  metadata: { name: string; labels?: Record<string, string> }
  spec: Record<string, unknown>
}

export const skinApi = {
  gallery(): Promise<GalleryState> {
    return http.get<GalleryState>('/skins').then((response) => response.data)
  },

  activate(name: string) {
    return http.post(`/skins/${name}/activate`)
  },

  duplicate(name: string, displayName?: string) {
    return http.post(`/skins/${name}/duplicate`, null, {
      params: displayName ? { displayName } : {},
    })
  },

  importSkin(document: unknown) {
    return http.post('/skins', document)
  },

  update(name: string, document: unknown) {
    return http.put(`/skins/${name}`, document)
  },

  remove(name: string) {
    return http.delete(`/skins/${name}`)
  },

  exportSkin(name: string): Promise<SkinDocument> {
    return http.get<SkinDocument>(`/skins/${name}/export`).then((response) => response.data)
  },
}

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const detail = error.response?.data?.detail || error.response?.data?.title
    if (detail) {
      return String(detail)
    }
    return `${error.response?.status ?? ''} ${error.message}`.trim()
  }
  return error instanceof Error ? error.message : String(error)
}
