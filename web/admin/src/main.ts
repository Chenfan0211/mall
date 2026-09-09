import { createPinia } from 'pinia';
import { createApp } from 'vue';
import 'element-plus/es/components/message/style/css';
import 'element-plus/es/components/message-box/style/css';
import App from './App.vue';
import { router } from './router';
import { setupPermDirective } from './directives/perm';
import './styles/app.scss';

const app = createApp(App);
app.use(createPinia()).use(router);
setupPermDirective(app);
app.mount('#app');
