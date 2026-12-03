import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import pinia from './store'

// Element Plus 及其完整样式与中文语言包
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

// 全局注册所有 Element Plus 图标
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 全局通用 SCSS 与 MediPaw 企业级设计系统样式
import '@/styles/variables.scss'
import '@/styles/common.scss'
import '@/styles/theme-medipaw.css'
import '@/styles/responsive.scss'

const app = createApp(App)

// 注册所有图标组件
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(pinia)
app.use(router)
app.use(ElementPlus, {
  locale: zhCn
})

app.mount('#app')
