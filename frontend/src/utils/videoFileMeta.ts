export interface VideoFileMeta {
  fileName: string
  fileSizeBytes: number
  durationSeconds?: number
  resolution?: string
  /** File's last-modified time (often when the camera finished recording), as yyyy-MM-dd and HH:mm */
  modifiedDate: string
  modifiedTime: string
}

const pad = (n: number) => String(n).padStart(2, '0')

/** Reads details from a video file chosen in the browser. Nothing is uploaded. */
export function readVideoFileMeta(file: File, timeoutMs = 8000): Promise<VideoFileMeta> {
  const d = new Date(file.lastModified)
  const base: VideoFileMeta = {
    fileName: file.name,
    fileSizeBytes: file.size,
    modifiedDate: `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`,
    modifiedTime: `${pad(d.getHours())}:${pad(d.getMinutes())}`,
  }

  return new Promise((resolve) => {
    const url = URL.createObjectURL(file)
    const video = document.createElement('video')
    let done = false
    const finish = (extra: Partial<VideoFileMeta>) => {
      if (done) return
      done = true
      clearTimeout(timer)
      URL.revokeObjectURL(url)
      video.removeAttribute('src')
      resolve({ ...base, ...extra })
    }
    // Some formats (for example certain .mts or .mov files) cannot be read by the browser.
    // In that case we still return the name and size.
    const timer = setTimeout(() => finish({}), timeoutMs)
    video.preload = 'metadata'
    video.onloadedmetadata = () =>
      finish({
        durationSeconds: Number.isFinite(video.duration) ? Math.round(video.duration) : undefined,
        resolution: video.videoWidth ? `${video.videoWidth}x${video.videoHeight}` : undefined,
      })
    video.onerror = () => finish({})
    video.src = url
  })
}
