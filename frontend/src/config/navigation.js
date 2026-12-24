import {
  House,
  Search,
  Box,
  EditPen,
  MagicStick,
  Tickets,
  Bell,
  User,
  UserFilled,
  CircleCheck,
  CollectionTag,
  SetUp,
  Warning,
  Histogram,
  Timer,
  Document,
} from '@element-plus/icons-vue'

export const groups = [
  { label: '工作台', items: [{ path: '/home', title: '首页概览', icon: House }] },
  {
    label: '失物招领',
    items: [
      { path: '/lost', title: '寻物信息', icon: Search, description: '浏览和筛选校园寻物信息。' },
      { path: '/found', title: '拾物信息', icon: Box, description: '浏览和筛选校园拾物信息。' },
      {
        path: '/publish',
        title: '发布信息',
        icon: EditPen,
        description: '发布寻物信息或登记拾获物品。',
      },
      {
        path: '/matches',
        title: '智能匹配',
        icon: MagicStick,
        description: '查看分类加权匹配结果与推荐依据。',
      },
    ],
  },
  {
    label: '我的事务',
    items: [
      {
        path: '/my-reports',
        title: '我的发布',
        icon: Tickets,
        description: '查看发布记录及审核、交接状态。',
      },
      {
        path: '/claims',
        title: '认领与交接',
        icon: CircleCheck,
        description: '处理认领申请、核验和双方交接确认。',
      },
      {
        path: '/messages',
        title: '站内消息',
        icon: Bell,
        description: '查看审核、匹配和认领通知。',
      },
      { path: '/profile', title: '个人中心', icon: User },
    ],
  },
  {
    label: '后台管理',
    admin: true,
    items: [
      { path: '/admin/users', title: '用户管理', icon: UserFilled },
      {
        path: '/admin/reviews',
        title: '信息审核',
        icon: CircleCheck,
        description: '审核寻物和拾物信息。',
      },
      {
        path: '/admin/dictionaries',
        title: '类别与地点字典',
        icon: CollectionTag,
        description: '维护物品类别和校园地点层级。',
      },
      {
        path: '/admin/matching',
        title: '匹配策略',
        icon: SetUp,
        description: '配置分类权重与推荐阈值。',
      },
      {
        path: '/admin/complaints',
        title: '认领争议',
        icon: Warning,
        description: '处理认领交接过程中提交的争议。',
      },
      {
        path: '/admin/statistics',
        title: '数据统计',
        icon: Histogram,
        description: '查看待办数据、审核和归还趋势、交接耗时。',
      },
      {
        path: '/admin/archive',
        title: '归档管理',
        icon: Timer,
        description: '归档已结束的记录，或恢复到归档前状态。',
      },
      {
        path: '/admin/logs',
        title: '操作日志',
        icon: Document,
        description: '查询重要业务和管理员操作记录。',
      },
    ],
  },
]
