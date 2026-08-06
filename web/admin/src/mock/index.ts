// 假数据开关：为 true 时前端不依赖后端，登录与页面数据全部走 mock。
// 后端联调阶段改为 false（或按环境变量控制）即可切回真实接口。
export const USE_MOCK = false;

// 模拟网络延迟，贴近真实加载体验
export function mockDelay<T>(data: T, ms = 260): Promise<T> {
    return new Promise((resolve) => setTimeout(() => resolve(data), ms));
}
