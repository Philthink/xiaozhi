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

/** RSA 公钥缓存 */
let publicKeyCache: string | null = null

/**
 * 获取 RSA 公钥（带缓存）
 */
export async function getPublicKey(): Promise<string> {
  if (publicKeyCache) return publicKeyCache
  const res = await request.get('/public-key').then(res => res.data)
  publicKeyCache = res.data.publicKey
  return publicKeyCache!
}

/**
 * 使用 RSA 公钥加密密码
 */
export async function encryptPassword(password: string): Promise<string> {
  const JSEncrypt = (await import('jsencrypt')).default
  const encrypt = new JSEncrypt()
  const pubKey = await getPublicKey()
  encrypt.setPublicKey(pubKey)
  const encrypted = encrypt.encrypt(password)
  if (!encrypted) throw new Error('密码加密失败')
  return encrypted
}

/** 用户API */
export const userApi = {
  /** 登录（密码自动 RSA 加密） */
  async login(data: LoginDTO): Promise<ApiResult<LoginVO>> {
    return request.post('/user/login', {
      username: data.username,
      password: await encryptPassword(data.password),
    }).then(res => res.data)
  },

  /** 注册（密码自动 RSA 加密） */
  async register(data: RegisterDTO): Promise<ApiResult<UserVO>> {
    return request.post('/user/register', {
      username: data.username,
      password: await encryptPassword(data.password),
      nickname: data.nickname,
    }).then(res => res.data)
  },

  /** 获取当前用户信息 */
  getCurrentUser(): Promise<ApiResult<UserVO>> {
    return request.get('/user/info').then(res => res.data)
  },
}
