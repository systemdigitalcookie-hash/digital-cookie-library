---
name: shorts-video-edit
description: Edit Thomas Yang's Digital Cookie YouTube Shorts with the approved v3 workflow (validated 26 Dec 2026). Use when cutting, mixing, captioning, covering, rendering, or delivering a vertical Short from Thomas's footage.
---

# Shorts video edit (v3)

Reusable workflow from the Nature walk and Planet Zoo Shorts that Thomas approved ("ok schedule", 26 Dec 2026). Vertical 1080x1920, 30 fps.

Follow these steps in order. Keep approved cuts. Ask Thomas when a line is unclear. Upload, publish, or schedule only after he asks.

## 1. Intake

- Download the source from the Drive folder.
- Probe with `ffprobe`: size, fps, rotation, audio channels.
- If one audio channel is dead, copy the live channel to both sides (`--keep-channels` in the cleaner, or an explicit channel copy).
- Transcribe with faster-whisper and word timestamps. If MP4 decode fails, extract a 16 kHz WAV first.

## 2. Cuts and subtitle confirmation

- Keep the approved cut timeline. Do not recut after Thomas says the cut looks ok.
- Subtitles use his words. Fix only clear mis-hearings of names or places.
- If a line is unclear because the voice was not clear, ask Thomas to confirm the exact words before the full edit.

## 3. Audio

- Script: `/workspace/video-audio/clean_and_mix.py` for dead-channel fix, RNNoise `sh.rnnn`, and loudness.
- Music: Arpent by Kevin MacLeod (CC0), `/workspace/video-audio/music/default.mp3`.
- Approved v2/v3 mix: gentle sidechain ducking so Arpent stays clearly audible under speech, about -18 to -20 dB under the voice. Target about -15.0 LUFS, true peak at or under -1.0 dBFS, left and right matched.
- Per-video gains used on 26 Dec: zoo gain -12.2 dB, nature gain -16.6 dB, duck ratio 2.0, threshold 0.03. See `edit/remix_v2_audible.py`.
- Soft two-note chime on the logo sting.
- v3 audio is the approved v2 mix with the removed 1.8s title silence trimmed from the start, so the chime starts with the sting.

## 4. Intro

- Intro is the 1.5s Digital Cookie logo sting only. No dark title panel.
- Real Digital Cookie logo, smooth pop/scale, soft chime, then a short fade into the footage.
- Shift speech, captions and graphics by 1.5s. Do not drop speech frames.

## 5. Cookie tip cards and like/subscribe popup

- Pack: `/workspace/video-assets/ui-pack/Sprout Lands - UI Pack - Basic pack/`.
- Panel: `Sprite sheets/Dialouge UI/Premade dialog box medium.png`, 9-slice widened and slightly heightened, scaled 2x with nearest-neighbour.
- Font: `fonts/pixelFont-7-8x14-sproutLands.ttf`, integer scale. The font is uppercase and has no "&" or middle dot, so write AND and a hyphen.
- Portrait slot holds the real Digital Cookie logo, nearest-neighbour scaled.
- Popup uses the same panel plus the pack heart and thumbs-up.
- Placement on 1080x1920: card image y=100, height 144, width 1000, centred. Visible panel about y=104 to 240. High, so it does not cover Thomas or the centre of the shot.
- Tip copy comes only from Thomas's own words in that video. Three tips per Short.
- Slide down from the top, fade out at the end.
- Generator: `edit/make_gfx_v3.py`.

## 6. Captions

- Dark rounded pill, thin gold edge, soft shadow.
- Bold white DejaVu Sans, thick dark outline.
- Spoken word yellow, slightly enlarged, in a small yellow highlight box.
- Keyword pops in orange, only on phrases he emphasises.
- Lower subtitle zone, pill bottom around y=1488, clear of the bottom Shorts UI.
- Generator: `edit/make_captions_v3.py`.

## 7. Blur

- Follow `/workspace/loom-blur/EDIT-RULES.md`, unless Thomas says otherwise for that video.
- On 26 Dec Thomas said no blur for these two Shorts.

## 8. Render

- Every preview and final renders on the Modal cloud GPU. Editing and graphics are prepared on the box.
- Preview: 720x1280, under 14 MB. `modal run edit/modal_render.py --mode preview`.
- Final: 1080x1920 H.264 High + AAC, under 95 MB. `modal run edit/modal_render.py --mode final`.
- If the Modal result download fails with a content-length error, the final is stored on Modal volume `dec26-finals` and pulled with `modal volume get`.
- Check upright orientation, loudness, channel match, and inspect frames of the sting, each tip, the popup and the captions.

## 9. Cover

- Custom 1080x1920 cover, one per Short.
- Real upright frame of Thomas from that Short. Never an AI-generated person. Prefer a source frame without burned-in captions.
- Bold high-contrast title, a few words, dark top scrim, lime accent, real Digital Cookie logo on a light plate.
- Keep text below the top safe area (start around y=260) and above the bottom UI.
- Script: `edit/make_covers_v3.py`.

## 10. Delivery

- Upload finals and covers to the Drive folder only when Thomas asks for that upload.
- YouTube Studio upload goes to "Digital Cookie | Notion and Lark Consultant", unlisted by default. Never make a video public without his OK.
- Do not post or schedule social posts without his OK.
- Set a custom cover. TikTok Shorts need a proper cover, not the auto first frame.
