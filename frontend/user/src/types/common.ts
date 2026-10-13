/** 统一响应体：后端 Result<T> */
export interface Result<T> {
  code: number
  message: string
  data: T
}

/** 分页入参：pageNum 从 1 开始 */
export interface PageQuery {
  pageNum: number
  pageSize: number
}

/** 分页返回：list 当前页数据，total 符合条件的总条数 */
export interface PageResult<T> {
  list: T[]
  total: number
  pageNum: number
  pageSize: number
}
