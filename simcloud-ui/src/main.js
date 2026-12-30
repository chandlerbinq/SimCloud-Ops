import { createApp } from 'vue'
import {
  ElDialog,
  ElDrawer,
  ElForm,
  ElFormItem,
  ElInput,
  ElInputNumber,
  ElOption,
  ElSelect,
  ElSwitch
} from 'element-plus'
import 'element-plus/dist/index.css'
import './styles/stripe-theme.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
for (const component of [
  ElDialog,
  ElDrawer,
  ElForm,
  ElFormItem,
  ElInput,
  ElInputNumber,
  ElOption,
  ElSelect,
  ElSwitch
]) {
  app.component(component.name, component)
}
app.use(router)
app.mount('#app')
