import { definePlugin } from '@halo-dev/console-shared'
import { defineComponent, h } from 'vue'

import SkinsView from './views/SkinsView.vue'

const permissions = ['plugin:zb-auth-skins:manage']

/**
 * 侧栏图标：一张带「人像」的登录卡片。
 * 带了图标后，这一项和「主题」「菜单」一样是「外观」组里的一级条目，不再像挂在「菜单」下面的子项。
 */
const IconAuthSkin = defineComponent({
  name: 'IconAuthSkin',
  render() {
    return h(
      'svg',
      {
        viewBox: '0 0 24 24',
        width: '1em',
        height: '1em',
        fill: 'none',
        stroke: 'currentColor',
        'stroke-width': 1.7,
        'stroke-linecap': 'round',
        'stroke-linejoin': 'round',
      },
      [
        h('rect', { x: 3, y: 4.5, width: 18, height: 15, rx: 2.5 }),
        h('path', { d: 'M3 9.5h18' }),
        h('circle', { cx: 12, cy: 14, r: 1.9 }),
        h('path', { d: 'M8.6 18.3c.5-1.5 1.8-2.3 3.4-2.3s2.9.8 3.4 2.3' }),
      ]
    )
  },
})

export default definePlugin({
  components: {},
  routes: [
    {
      parentName: 'Root',
      route: {
        path: '/auth-skins',
        name: 'AuthSkins',
        component: SkinsView,
        meta: {
          title: '登录注册美化',
          searchable: true,
          permissions,
          menu: {
            name: '登录注册美化',
            group: 'interface',
            icon: IconAuthSkin,
            priority: 1,
          },
        },
      },
    },
  ],
  extensionPoints: {},
})
