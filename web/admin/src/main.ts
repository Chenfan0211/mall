import ElementPlus from 'element-plus';
import 'element-plus/dist/index.css';
import { createPinia } from 'pinia';
import { createApp } from 'vue';
import App from './App.vue';
import { router } from './router';
import { setupPermDirective } from './directives/perm';
import './styles/app.scss';

const app = createApp(App);
app.use(createPinia()).use(router).use(ElementPlus);
setupPermDirective(app);
app.mount('#app');
