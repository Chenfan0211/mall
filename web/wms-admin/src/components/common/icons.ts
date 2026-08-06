// 按需引入 Lucide 图标注册表：仅打包实际用到的图标，避免 `import *` 全量打包主包膨胀。
// 新增页面用到新图标时，在此显式补充 import 与 registry 映射即可。
import {
    ArrowLeftRight,
    ArrowUpToLine,
    BarChart3,
    Bell,
    Boxes,
    ChevronDown,
    ChevronRight,
    Circle,
    FileOutput,
    House,
    Inbox,
    Info,
    LayoutDashboard,
    ListChecks,
    PackageCheck,
    PackageOpen,
    Route,
    ScrollText,
    Search,
    Settings,
    ShieldAlert,
    ShoppingCart,
    TrendingDown,
    TrendingUp,
    TriangleAlert,
    Truck,
    Undo2,
    Warehouse,
    X
} from 'lucide-vue-next';
import type { Component } from 'vue';

export const iconRegistry: Record<string, Component> = {
    ArrowLeftRight,
    ArrowUpToLine,
    BarChart3,
    Bell,
    Boxes,
    ChevronDown,
    ChevronRight,
    Circle,
    FileOutput,
    House,
    Inbox,
    Info,
    LayoutDashboard,
    ListChecks,
    PackageCheck,
    PackageOpen,
    Route,
    ScrollText,
    Search,
    Settings,
    ShieldAlert,
    ShoppingCart,
    TrendingDown,
    TrendingUp,
    TriangleAlert,
    Truck,
    Undo2,
    Warehouse,
    X
};

// 兜底图标（未注册名时使用）
export const fallbackIcon = Circle;
