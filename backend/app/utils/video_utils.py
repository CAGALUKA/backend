"""
video_utils.py  —  OpenCV tabanlı video / frame yardımcı fonksiyonları.
"""

import base64
import os

import cv2
import numpy as np


def frame_to_base64(frame: np.ndarray, quality: int = 85) -> str:
    encode_params = [cv2.IMWRITE_JPEG_QUALITY, quality]
    success, buffer = cv2.imencode(".jpg", frame, encode_params)
    if not success:
        raise RuntimeError("Frame JPEG'e encode edilemedi.")
    return base64.b64encode(buffer).decode("utf-8")


def get_video_frame(video_path: str, frame_index: int = 0) -> np.ndarray:
    if not os.path.exists(video_path):
        raise FileNotFoundError(f"Video bulunamadı: {video_path}")

    cap = cv2.VideoCapture(video_path)
    total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))

    if frame_index >= total_frames:
        cap.release()
        raise ValueError(
            f"frame_index={frame_index} geçersiz. "
            f"Video toplam {total_frames} frame içeriyor."
        )

    cap.set(cv2.CAP_PROP_POS_FRAMES, frame_index)
    ret, frame = cap.read()
    cap.release()

    if not ret or frame is None:
        raise ValueError(f"Frame {frame_index} okunamadı: {video_path}")

    return frame


def get_video_info(video_path: str) -> dict:
    if not os.path.exists(video_path):
        raise FileNotFoundError(f"Video bulunamadı: {video_path}")

    cap = cv2.VideoCapture(video_path)
    info = {
        "total_frames": int(cap.get(cv2.CAP_PROP_FRAME_COUNT)),
        "fps": cap.get(cv2.CAP_PROP_FPS),
        "width": int(cap.get(cv2.CAP_PROP_FRAME_WIDTH)),
        "height": int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT)),
        "duration_seconds": 0.0,
    }
    fps = info["fps"]
    if fps and fps > 0:
        info["duration_seconds"] = round(info["total_frames"] / fps, 2)
    cap.release()
    return info


def process_and_save_video(
    input_path: str,
    output_path: str,
    detector,
    skip_frames: int = 1,
) -> dict:
    if not os.path.exists(input_path):
        raise FileNotFoundError(f"Video bulunamadı: {input_path}")

    cap = cv2.VideoCapture(input_path)
    fps = cap.get(cv2.CAP_PROP_FPS) or 25.0
    width = int(cap.get(cv2.CAP_PROP_FRAME_WIDTH))
    height = int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))
    total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))

    # H.264 dene, olmuyorsa mp4v'ye düş
    writer = None
    for codec in ["avc1", "H264", "mp4v"]:
        fourcc = cv2.VideoWriter_fourcc(*codec)
        writer = cv2.VideoWriter(output_path, fourcc, fps, (width, height))
        if writer.isOpened():
            print(f"[video_utils] Codec kullanılıyor: {codec}")
            break

    if writer is None or not writer.isOpened():
        cap.release()
        raise RuntimeError("Video yazıcı açılamadı — codec uyumsuzluğu.")

    processed = 0
    frame_idx = 0
    last_annotated = None

    while True:
        ret, frame = cap.read()
        if not ret:
            break

        if frame_idx % skip_frames == 0:
            result = detector.detect_frame(frame)
            last_annotated = result["annotated_frame"]
            processed += 1
        else:
            last_annotated = frame if last_annotated is None else last_annotated

        writer.write(last_annotated)
        frame_idx += 1

    cap.release()
    writer.release()

    if not os.path.exists(output_path) or os.path.getsize(output_path) == 0:
        raise RuntimeError(f"Çıktı dosyası oluşturulamadı: {output_path}")

    return {
        "total_frames": total_frames,
        "processed_frames": processed,
        "fps": fps,
        "output_path": output_path,
    }
