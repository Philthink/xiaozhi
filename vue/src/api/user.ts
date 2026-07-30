import request from './request'
import type { ApiResult } from './request'

/** 登录请求 */
export interface LoginDTO {
  username: string
  password: string
}

/** 注册请求 */
export interface RegisterDTO {
  username: string
  password: string
  nickname?: string
}

/** 登录响应 */
export interface LoginVO {
  token: string
  tokenType: string
  user: UserVO
}

/** 用户信息 */
export interface UserVO {
  id: number
  username: string
  nickname: string
  avatar: string
  role: string
  status: number
  createTime: string
}

/** 用户API */
export const userApi = {
  /** 登录 */
  login(data: LoginDTO): Promise<ApiResult<LoginVO>> {
    return request.post('/user/login', data).then(res => res.data)
  },

  /** 注册 */
  register(data: RegisterDTO): Promise<ApiResult<UserVO>> {
    return request.post('/user/register', data).then(res => res.data)
  },

  /** 获取当前用户信息 */
  getCurrentUser(): Promise<ApiResult<UserVO>> {
    return request.get('/user/info').then(res => res.data)
  },
}
