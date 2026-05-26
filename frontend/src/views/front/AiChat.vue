<template>
  <div class="page-container">
    <div class="section-title">智能AI助手</div>
    <el-card>
      <div ref="chatBox" style="height:520px;overflow-y:auto;padding:12px;background:#fafafa;border-radius:6px">
        <div class="chat-row bot">
          <div class="chat-bubble">
            你好呀！我是你的智能旅游小助手 🤖。<br/>
            可以问我：「推荐北京景点」「上海酒店」「云南行程」「杭州美食」「张家界」
          </div>
        </div>
        <div v-for="(m, i) in messages" :key="i" class="chat-row" :class="m.role">
          <div class="chat-bubble">
            <div>{{ m.text }}</div>
            <div v-if="m.items && m.items.length" class="chat-items">
              <div class="chat-item" v-for="it in m.items" :key="it.id" @click="goItem(m.type, it)">
                <img :src="it.cover" />
                <div style="font-weight:600">{{ it.name || it.title }}</div>
                <div style="color:#999">{{ it.city }} <template v-if="it.price">¥{{ it.price }}</template><template v-if="it.ticketPrice">¥{{ it.ticketPrice }}</template></div>
              </div>
            </div>
            <div v-if="m.type === 'city' && m.data" style="margin-top:8px">
              <div v-for="key in Object.keys(m.data)" :key="key">
                <div style="font-weight:600;margin-top:6px">{{ keyLabel(key) }}</div>
                <div class="chat-items">
                  <div class="chat-item" v-for="it in m.data[key]" :key="key + '_' + it.id" @click="goItem(keyToType(key), it)">
                    <img :src="it.cover" />
                    <div style="font-weight:600">{{ it.name || it.title }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
      <div style="display:flex;gap:8px;margin-top:12px">
        <el-input v-model="input" placeholder="输入你的问题" @keyup.enter="send" :disabled="loading" />
        <el-button type="primary" @click="send" :loading="loading">发送</el-button>
      </div>
      <div style="margin-top:8px;color:#999;font-size:12px">
        <span style="margin-right:12px;cursor:pointer" v-for="q in quick" :key="q" @click="input=q;send()">#{{ q }}</span>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ai } from '../../api/modules'
const router = useRouter()
const messages = ref([])
const input = ref('')
const loading = ref(false)
const chatBox = ref(null)
const quick = ['推荐北京景点', '杭州酒店', '云南行程', '三亚美食', '张家界']

async function send() {
  const q = input.value.trim()
  if (!q) return
  messages.value.push({ role: 'user', text: q })
  input.value = ''
  loading.value = true
  await scroll()
  try {
    const res = await ai.chat(q)
    const d = res.data
    messages.value.push({ role: 'bot', text: d.reply, type: d.type, items: d.items, data: d.data })
  } catch (e) {
    messages.value.push({ role: 'bot', text: '抱歉，AI暂时无法回答' })
  } finally {
    loading.value = false
    await scroll()
  }
}
function keyLabel(k) { return ({ scenics: '景点', hotels: '酒店', foods: '美食', routes: '路线' })[k] || k }
function keyToType(k) { return ({ scenics: 'scenic', hotels: 'hotel', foods: 'food', routes: 'route' })[k] }
function goItem(type, it) {
  if (type === 'scenic') router.push('/front/scenic/' + it.id)
  else if (type === 'hotel') router.push('/front/hotel/' + it.id)
  else if (type === 'route') router.push('/front/route/' + it.id)
}
async function scroll() {
  await nextTick()
  if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
}
</script>
