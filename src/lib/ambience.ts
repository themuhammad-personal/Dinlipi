import type { Weather } from './clock'

// Everything is generated locally. Long, independently filtered noises make the water,
// moving air and rainfall; short pitched envelopes make distant birds and crickets.
export class Ambience {
  private ctx = new AudioContext()
  private master = this.ctx.createGain()
  private rain = this.ctx.createGain()
  private breeze = this.ctx.createGain()
  private night = false
  private weather: Weather = 'fair'
  private nextCall = 0
  private stopped = false

  async play(weather: Weather, night: boolean) {
    const ctx = this.ctx
    if (ctx.state === 'suspended') await ctx.resume()
    if (this.stopped) return
    this.master.gain.value = 0
    this.breeze.gain.value = 0.19
    this.rain.gain.value = 0
    this.master.connect(ctx.destination)
    const buffer = ctx.createBuffer(2, ctx.sampleRate * 5, ctx.sampleRate)
    for (let channel = 0; channel < 2; ++channel) {
      const data = buffer.getChannelData(channel)
      for (let i = 0; i < data.length; i++) data[i] = 2 * Math.random() - 1
    }
    const band = (gain: GainNode, freq: number, type: BiquadFilterType, rate: number) => {
      const source = ctx.createBufferSource()
      source.buffer = buffer
      source.loop = true
      source.playbackRate.value = rate
      const eq = ctx.createBiquadFilter()
      eq.type = type
      eq.Q.value = 0.48
      eq.frequency.value = freq
      source.connect(eq).connect(gain).connect(this.master)
      source.start()
    }
    const river = ctx.createGain()
    river.gain.value = 0.088
    band(river, 720, 'bandpass', 0.93)
    band(this.breeze, 260, 'lowpass', 0.71)
    band(this.rain, 3500, 'bandpass', 1.15)
    for (const speed of [0.18, 0.257, 0.52]) {
      const tide = ctx.createOscillator()
      tide.frequency.value = speed
      const gain = ctx.createGain()
      gain.gain.value = 0.016
      tide.connect(gain).connect(river.gain)
      tide.start()
    }
    this.master.gain.linearRampToValueAtTime(0.6, ctx.currentTime + 1.2)
    this.setEnvironment(weather, night)
    this.nextCall = window.setTimeout(this.birdsong, 850)
  }

  setEnvironment(weather: Weather, night: boolean) {
    this.night = night
    this.weather = weather
    this.rain.gain.setTargetAtTime(weather === 'rain' ? 0.149 : 0, this.ctx.currentTime, 0.5)
    this.breeze.gain.setTargetAtTime(weather === 'rain' || weather === 'cloudy' ? 0.32 : 0.19, this.ctx.currentTime, 0.9)
  }

  private birdsong = () => {
    if (this.stopped) return
    const ctx = this.ctx
    const pan = ctx.createStereoPanner()
    pan.pan.value = Math.random() * 1.6 - 0.8
    pan.connect(this.master)
    const count = this.night ? 6 : 2 + Math.floor(Math.random() * 3)
    const pitch = this.night ? 4200 : 1650 + Math.random() * 1450
    if (this.weather !== 'rain') {
      for (let i = 0; i < count; i++) {
        const start = ctx.currentTime + i * (this.night ? 0.085 : 0.24)
        const note = ctx.createOscillator()
        const env = ctx.createGain()
        const length = this.night ? 0.059 : 0.108 + Math.random() * 0.09
        const hz = this.night ? pitch : pitch * (0.9 + Math.random() * 0.22)
        note.frequency.setValueAtTime(hz, start)
        note.frequency.exponentialRampToValueAtTime(hz * (this.night ? 1.02 : 1.3), start + length * 0.33)
        note.frequency.exponentialRampToValueAtTime(hz * (this.night ? 1 : 0.82), start + length)
        env.gain.setValueAtTime(0, start)
        env.gain.linearRampToValueAtTime(this.night ? 0.004 : 0.013, start + length * 0.22)
        env.gain.exponentialRampToValueAtTime(0.00001, start + length)
        note.connect(env).connect(pan)
        note.start(start)
        note.stop(start + length + 0.01)
        if (i === count - 1) note.onended = () => pan.disconnect()
      }
    } else pan.disconnect()
    this.nextCall = window.setTimeout(this.birdsong, (this.night ? 1500 : 4600) + Math.random() * 5400)
  }

  stop() {
    if (this.stopped) return
    this.stopped = true
    clearTimeout(this.nextCall)
    this.master.gain.cancelScheduledValues(this.ctx.currentTime)
    this.master.gain.setTargetAtTime(0, this.ctx.currentTime, 0.095)
    window.setTimeout(() => { void this.ctx.close() }, 480)
  }
}
