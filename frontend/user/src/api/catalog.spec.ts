import { describe, expect, it } from 'vitest'
import { getCategories, getShops } from './catalog'

describe('商家查询（Mock 数据源）', () => {
  it('返回分页结构与总数', async () => {
    const result = await getShops({ pageNum: 1, pageSize: 3 })
    expect(result.list.length).toBeLessThanOrEqual(3)
    expect(result.total).toBeGreaterThan(0)
    expect(result.pageNum).toBe(1)
  })

  it('按关键词过滤商家与菜品', async () => {
    const result = await getShops({ keyword: '奶茶', pageSize: 20 })
    expect(result.list.length).toBeGreaterThan(0)
    expect(result.list.every((shop) => shop.name.includes('奶茶'))).toBe(true)
  })

  it('按销量排序时降序排列', async () => {
    const result = await getShops({ sort: 'sales', pageSize: 20 })
    const sales = result.list.map((shop) => shop.monthlySales)
    expect([...sales].sort((a, b) => b - a)).toEqual(sales)
  })

  it('无匹配结果时返回空列表', async () => {
    const result = await getShops({ keyword: '不存在的商家名称', pageSize: 20 })
    expect(result.list).toEqual([])
    expect(result.total).toBe(0)
  })

  it('分类列表包含原型中的 10 个分类', async () => {
    const categories = await getCategories()
    expect(categories).toHaveLength(10)
    expect(categories.map((item) => item.name)).toContain('奶茶')
  })
})
