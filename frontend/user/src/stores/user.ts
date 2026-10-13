import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getOverview, getProfile } from '@/api/user'
import type { UserOverview, UserProfile } from '@/types'

const anonymousProfile: UserProfile = {
  id: 0,
  nickname: '未登录',
  avatarUrl: '',
  phone: '',
  loggedIn: false,
}

export const useUserStore = defineStore('user', () => {
  const profile = ref<UserProfile>({ ...anonymousProfile })
  const overview = ref<UserOverview>({ orderCount: 0, totalAmountFen: 0, couponCount: 0 })
  const loaded = ref(false)

  async function load(): Promise<void> {
    try {
      profile.value = await getProfile()
      overview.value = await getOverview()
    } finally {
      loaded.value = true
    }
  }

  const loggedIn = computed(() => profile.value.loggedIn)

  return { profile, overview, loaded, loggedIn, load }
})
