package com.doan.studyy.features.room.data

import android.content.Context
import android.os.Build
import com.doan.studyy.R
import com.twilio.audioswitch.AudioDevice
import io.livekit.android.LiveKit
import io.livekit.android.audio.ScreenAudioCapturer
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.participant.Participant
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.LocalAudioTrack
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoCaptureParameter
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import livekit.org.webrtc.RendererCommon
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Cau noi giua UI (Java) va LiveKit (Kotlin, coroutine). Giu mot [Room] duy nhat
 * song ngoai vong doi Fragment: mo Menu / Thiet bi se huy view cua phong goi,
 * nhung cuoc goi phai tiep tuc. Chi [leave] moi ngat cuoc goi.
 */
object MeetingClient {

    class Person(
        @JvmField val identity: String,
        @JvmField val name: String,
        @JvmField val local: Boolean,
        @JvmField val speaking: Boolean,
        @JvmField val micOn: Boolean,
        @JvmField val cameraOn: Boolean,
        @JvmField val screenOn: Boolean,
    )

    interface Listener {
        fun onChanged()
        fun onFailed(message: String)
        fun onShareFailed(message: String) {}
    }

    private var scope: CoroutineScope? = null
    private var room: Room? = null
    private var roomName: String? = null
    private var listener: Listener? = null

    /** Nguoi nghe trang thai chung (vd. banner "dang trong cuoc goi" o MainActivity). */
    private val stateListeners = CopyOnWriteArrayList<Runnable>()

    // Cai dat cua nguoi dung, giu trong suot cuoc goi.
    private var shareAudio = false
    private var deafened = false
    private var quality = QUALITY_HIGH
    private var screenAudio: ScreenAudioCapturer? = null

    /** Callback khong tron them gi, dung de thay cho bo thu am thanh man hinh da giai phong. */
    private val NO_AUDIO_MIX = object : io.livekit.android.audio.AudioBufferCallback {
        override fun onBuffer(
            buffer: java.nio.ByteBuffer,
            audioFormat: Int,
            channelCount: Int,
            sampleRate: Int,
            bytesRead: Int,
            captureTimeNs: Long,
        ): Long = captureTimeNs
    }

    const val QUALITY_LOW = 0
    const val QUALITY_MEDIUM = 1
    const val QUALITY_HIGH = 2

    @JvmStatic
    @get:JvmName("isActive")
    val active: Boolean get() = room != null

    @JvmStatic
    fun currentRoom(): String? = roomName

    @JvmStatic
    fun setListener(value: Listener?) {
        listener = value
    }

    /** Chi go listener neu slot van la cua [value]; man hinh moi co the da dang ky truoc khi man cu bi huy. */
    @JvmStatic
    fun clearListener(value: Listener) {
        if (listener === value) listener = null
    }

    @JvmStatic
    fun addStateListener(value: Runnable) {
        stateListeners.addIfAbsent(value)
    }

    @JvmStatic
    fun removeStateListener(value: Runnable) {
        stateListeners.remove(value)
    }

    /** Bao cho UI ve lai (vd. khi vao/ra cua so PiP). */
    @JvmStatic
    fun notifyState() = fire()

    private fun fire() {
        listener?.onChanged()
        for (s in stateListeners) s.run()
    }

    /** Vao phong. Neu dang o dung phong nay thi bo qua (mo lai man hinh sau khi vao Menu). */
    @JvmStatic
    fun join(context: Context, url: String, token: String, name: String) {
        if (room != null && roomName == name) {
            fire()
            return
        }
        leave()
        val app = context.applicationContext
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope = s
        roomName = name
        s.launch {
            try {
                val r = LiveKit.create(app)
                room = r
                applyQuality(r)
                launch {
                    r.events.events.collect {
                        if (deafened) applyDeafen()
                        fire()
                    }
                }
                r.connect(url, token)
                runCatching { r.localParticipant.setMicrophoneEnabled(true) }
                fire()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                leave()
                listener?.onFailed(e.message ?: "Không kết nối được phòng gọi")
            }
        }
    }

    @JvmStatic
    fun people(): List<Person> {
        val r = room ?: return emptyList()
        val out = ArrayList<Person>()
        out.add(toPerson(r.localParticipant, true))
        for (p in r.remoteParticipants.values) {
            out.add(toPerson(p, false))
        }
        return out
    }

    private fun toPerson(p: Participant, local: Boolean): Person {
        val id = p.identity?.value ?: ""
        val name = p.name?.takeIf { it.isNotBlank() } ?: id
        // Dang chia se = con ban publish man hinh va chua bi tat/muted; het chia se thi o dong ngay.
        val screen = p.getTrackPublication(Track.Source.SCREEN_SHARE)
        val sharing = screen != null && !screen.muted
        return Person(id, name, local, p.isSpeaking, p.isMicrophoneEnabled, p.isCameraEnabled, sharing)
    }

    @JvmStatic
    fun isMicOn(): Boolean = room?.localParticipant?.isMicrophoneEnabled ?: false

    @JvmStatic
    fun isCameraOn(): Boolean = room?.localParticipant?.isCameraEnabled ?: false

    @JvmStatic
    fun toggleMic() {
        val r = room ?: return
        scope?.launch {
            runCatching { r.localParticipant.setMicrophoneEnabled(!r.localParticipant.isMicrophoneEnabled) }
            fire()
        }
    }

    @JvmStatic
    fun toggleCamera() {
        val r = room ?: return
        scope?.launch {
            runCatching { r.localParticipant.setCameraEnabled(!r.localParticipant.isCameraEnabled) }
            fire()
        }
    }

    /** Doi camera truoc/sau cua chinh minh (chi co tac dung khi camera dang bat). */
    @JvmStatic
    fun flipCamera() {
        val r = room ?: return
        val track = r.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
            ?: return
        val next = if (track.options.position == CameraPosition.BACK) CameraPosition.FRONT
        else CameraPosition.BACK
        track.switchCamera(null, next)
        // Vi tri moi chi cap nhat sau khi camera mo xong; ve lai de cap nhat guong soi.
        scope?.launch {
            delay(700)
            fire()
        }
    }

    @JvmStatic
    fun isScreenSharing(): Boolean = room?.localParticipant?.isScreenShareEnabled ?: false

    /** Bat chia se man hinh; [permissionData] la Intent tra ve tu MediaProjection. */
    @JvmStatic
    fun startScreenShare(permissionData: android.content.Intent) {
        val r = room ?: return
        scope?.launch {
            try {
                r.localParticipant.setScreenShareEnabled(
                    true,
                    io.livekit.android.room.track.screencapture.ScreenCaptureParams(permissionData),
                )
                if (shareAudio) attachScreenAudio(r)
            } catch (e: Exception) {
                listener?.onShareFailed(e.message ?: "Không chia sẻ được màn hình")
            }
            fire()
        }
    }

    @JvmStatic
    fun stopScreenShare() {
        val r = room ?: return
        scope?.launch {
            runCatching { r.localParticipant.setScreenShareEnabled(false) }
            releaseScreenAudio()
            fire()
        }
    }

    /** Tron am thanh he thong (media) vao luong mic; can Android 10+ va mic dang co track. */
    private fun attachScreenAudio(r: Room) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            listener?.onShareFailed("Chia sẻ kèm âm thanh cần Android 10 trở lên.")
            return
        }
        val screen = r.localParticipant.getTrackPublication(Track.Source.SCREEN_SHARE)?.track
            ?: return
        val mic = r.localParticipant.getTrackPublication(Track.Source.MICROPHONE)?.track as? LocalAudioTrack
        if (mic == null) {
            listener?.onShareFailed("Hãy bật mic để chia sẻ kèm âm thanh.")
            return
        }
        releaseScreenAudio()
        val capturer = ScreenAudioCapturer.createFromScreenShareTrack(screen)
        screenAudio = capturer
        mic.setAudioBufferCallback(capturer)
    }

    private fun releaseScreenAudio() {
        // Thao callback khoi mic truoc, neu khong mic van goi vao bo thu da giai phong.
        val r = room
        val mic = r?.localParticipant?.getTrackPublication(Track.Source.MICROPHONE)?.track as? LocalAudioTrack
        runCatching { mic?.setAudioBufferCallback(NO_AUDIO_MIX) }
        screenAudio?.releaseAudioResources()
        screenAudio = null
    }

    // ---- Cai dat ----------------------------------------------------------------------

    @JvmStatic
    fun isShareAudio(): Boolean = shareAudio

    @JvmStatic
    fun setShareAudio(value: Boolean) {
        shareAudio = value
    }

    @JvmStatic
    fun isDeafened(): Boolean = deafened

    /** Tat nghe: dat am luong moi nguoi khac ve 0 (mic cua minh khong doi). */
    @JvmStatic
    fun setDeafened(value: Boolean) {
        deafened = value
        applyDeafen()
        fire()
    }

    private fun applyDeafen() {
        val r = room ?: return
        val volume = if (deafened) 0.0 else 1.0
        for (p in r.remoteParticipants.values) {
            for ((_, t) in p.audioTrackPublications) {
                (t as? RemoteAudioTrack)?.setVolume(volume)
            }
        }
    }

    @JvmStatic
    fun getQuality(): Int = quality

    @JvmStatic
    fun setQuality(level: Int) {
        quality = level
        val r = room ?: return
        applyQuality(r)
        // Chi khi camera dang bat moi khoi dong lai (khong tu bat lai camera da tat), giu
        // nguyen huong truoc/sau dang dung.
        if (!r.localParticipant.isCameraEnabled) return
        val track = r.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
            ?: return
        track.restartTrack(
            track.options.copy(captureParams = r.localParticipant.videoTrackCaptureDefaults.captureParams),
            null,
        )
    }

    private fun applyQuality(r: Room) {
        val params = when (quality) {
            QUALITY_LOW -> VideoCaptureParameter(640, 360, 15)
            QUALITY_MEDIUM -> VideoCaptureParameter(960, 540, 24)
            else -> VideoCaptureParameter(1280, 720, 30)
        }
        r.localParticipant.videoTrackCaptureDefaults =
            r.localParticipant.videoTrackCaptureDefaults.copy(captureParams = params)
    }

    /** Ten hien thi cua cac thiet bi am thanh dau ra (loa trong, loa ngoai, bluetooth, tai nghe). */
    @JvmStatic
    fun audioOutputs(): List<String> =
        room?.audioSwitchHandler?.availableAudioDevices?.map { label(it) } ?: emptyList()

    /** Vi tri thiet bi dang dung trong [audioOutputs]; -1 neu chua biet. */
    @JvmStatic
    fun currentAudioOutput(): Int {
        val h = room?.audioSwitchHandler ?: return -1
        return h.availableAudioDevices.indexOf(h.selectedAudioDevice)
    }

    @JvmStatic
    fun selectAudioOutput(index: Int) {
        val h = room?.audioSwitchHandler ?: return
        val device = h.availableAudioDevices.getOrNull(index) ?: return
        h.selectDevice(device)
        fire()
    }

    private fun label(d: AudioDevice): String = when (d) {
        is AudioDevice.Earpiece -> "Loa trong"
        is AudioDevice.Speakerphone -> "Loa ngoài"
        is AudioDevice.BluetoothHeadset -> "Bluetooth · ${d.name}"
        is AudioDevice.WiredHeadset -> "Tai nghe có dây"
        else -> d.name
    }

    // ---- Video ------------------------------------------------------------------------

    // View nao da duoc initVideoRenderer (chi duoc goi mot lan tren moi view).
    private val ready: MutableSet<TextureViewRenderer> =
        java.util.Collections.newSetFromMap(java.util.WeakHashMap())

    /**
     * Gan video cua [identity] vao [view]: man hinh chia se neu co, khong thi camera.
     * Goi lai nhieu lan an toan: cung track thi khong lam gi. Tra ve true khi co track de ve.
     */
    @JvmStatic
    fun bindVideo(view: TextureViewRenderer, identity: String): Boolean =
        bindVideo(view, identity, true)

    /**
     * [screen] = true chi lay man hinh chia se (o "man hinh cua X"), false chi lay camera.
     * Track dang tat (muted) coi nhu khong co: o tro ve avatar thay vi giu khung hinh cuoi.
     */
    @JvmStatic
    fun bindVideo(view: TextureViewRenderer, identity: String, screen: Boolean): Boolean {
        val r = room ?: return false
        val p: Participant? =
            if (r.localParticipant.identity?.value == identity) r.localParticipant
            else r.remoteParticipants.values.firstOrNull { it.identity?.value == identity }
        val pub = p?.getTrackPublication(if (screen) Track.Source.SCREEN_SHARE else Track.Source.CAMERA)
        val track = if (pub != null && !pub.muted) pub.track as? VideoTrack else null

        val back = (track as? LocalVideoTrack)?.options?.position == CameraPosition.BACK
        view.setMirror(p === r.localParticipant && !screen && !back)

        val current = view.getTag(R.id.trv_meeting_video) as? VideoTrack
        if (current === track) return track != null
        current?.removeRenderer(view)
        view.setTag(R.id.trv_meeting_video, track)
        if (track == null) return false

        if (ready.add(view)) r.initVideoRenderer(view)
        view.setScalingType(
            if (screen) RendererCommon.ScalingType.SCALE_ASPECT_FIT
            else RendererCommon.ScalingType.SCALE_ASPECT_FILL,
        )
        track.addRenderer(view)
        return true
    }

    /** Go sink va giai phong renderer; goi khi view bi huy hoac ve lai tile. */
    @JvmStatic
    fun releaseVideo(view: TextureViewRenderer) {
        (view.getTag(R.id.trv_meeting_video) as? VideoTrack)?.removeRenderer(view)
        view.setTag(R.id.trv_meeting_video, null)
        if (ready.remove(view)) view.release()
    }

    @JvmStatic
    fun leave() {
        releaseScreenAudio()
        room?.disconnect()
        room?.release()
        room = null
        roomName = null
        scope?.cancel()
        scope = null
        deafened = false
        for (s in stateListeners) s.run()
    }
}
