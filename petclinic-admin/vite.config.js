import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src')
    }
  },
  server: {
    port: 3000,
    host: '0.0.0.0',
    open: false,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        configure: (proxy) => {
          proxy.on('error', (err, req, res) => {
            if (res && res.writeHead) {
              res.writeHead(200, {
                'Content-Type': 'application/json;charset=utf-8'
              })
              const url = req.url || ''
              let result = { code: 200, message: '演示模式自动仿真', data: null }

              if (url.includes('/visits/today-stats')) {
                result.data = { waitingCount: 8, inVisitCount: 3, completedCount: 24, missedCount: 1 }
              } else if (url.includes('/appointments')) {
                result.data = {
                  records: [
                    { id: 1, appointCode: 'AP20261117001', petName: '可可', species: '犬', breed: '金毛寻回犬', ownerName: '李建国', ownerPhone: '13800138001', deptName: '1号内科诊室', doctorName: '张医生 (主治)', timeSlot: '09:00~09:30', ticketNumber: 'A001', status: 'IN_VISIT' },
                    { id: 2, appointCode: 'AP20261117002', petName: '咪咪', species: '猫', breed: '英国短毛猫', ownerName: '赵小雅', ownerPhone: '13900139002', deptName: '2号外科诊室', doctorName: '王医生 (主任)', timeSlot: '09:30~10:00', ticketNumber: 'B002', status: 'WAITING' },
                    { id: 3, appointCode: 'AP20261117003', petName: '豆豆', species: '犬', breed: '柯基犬', ownerName: '陈志强', ownerPhone: '13700137003', deptName: '3号疫苗绝育诊室', doctorName: '刘医生 (执业)', timeSlot: '10:00~10:30', ticketNumber: 'C001', status: 'WAITING' },
                    { id: 4, appointCode: 'AP20261117004', petName: '汤圆', species: '猫', breed: '布偶猫', ownerName: '林美美', ownerPhone: '13600136004', deptName: '1号内科诊室', doctorName: '张医生 (主治)', timeSlot: '10:30~11:00', ticketNumber: null, status: 'BOOKED' }
                  ],
                  total: 4,
                  pageNum: 1,
                  pageSize: 10
                }
              } else if (url.includes('/queue/screen') || url.includes('/queue/status')) {
                result.data = [
                  { roomId: 1, roomNumber: '101', roomName: '1号内科诊室', doctorName: '张医生 (主治医师)', currentTicket: { ticketNumber: 'A001', petName: '可可', breed: '金毛犬', ownerName: '李建国', callCount: 1, status: 1 }, waitingList: [{ ticketNumber: 'A002', petName: '咪咪', breed: '英短蓝猫', ownerName: '王芳', waitMinutes: 12 }, { ticketNumber: 'A003', petName: '旺财', breed: '中华田园犬', ownerName: '张伟', waitMinutes: 5 }] },
                  { roomId: 2, roomNumber: '102', roomName: '2号外科诊室', doctorName: '王医生 (主任医师)', currentTicket: { ticketNumber: 'B001', petName: '豆豆', breed: '柯基犬', ownerName: '陈志强', callCount: 2, status: 1 }, waitingList: [{ ticketNumber: 'B002', petName: '皮皮', breed: '泰迪犬', ownerName: '赵敏', waitMinutes: 8 }] },
                  { roomId: 3, roomNumber: '103', roomName: '3号疫苗绝育诊室', doctorName: '刘医生 (执业兽医)', currentTicket: null, waitingList: [{ ticketNumber: 'C001', petName: '雪球', breed: '萨摩耶', ownerName: '孙磊', waitMinutes: 15 }] }
                ]
              } else {
                result.data = []
              }
              res.end(JSON.stringify(result))
            }
          })
        }
      },
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
        changeOrigin: true
      }
    }
  }
})
