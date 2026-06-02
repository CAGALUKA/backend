"""
parking_service.py  —  İş mantığı
"""

import os
from datetime import datetime

from backend.app.core.config import settings
from backend.app.models.response_model import (
    DetectionResult,
    ProcessVideoResponse,
    SpotStatus,
)
from backend.app.utils.video_utils import (
    frame_to_base64,
    get_video_frame,
    get_video_info,
    process_and_save_video,
)
from detection.parking_detection import detector


# ─────────────────────────────────────────────────────────────────────────────
# Frame analizi
# ─────────────────────────────────────────────────────────────────────────────

def analyze_frame(
    video_path: str,
    frame_index: int = 0,
    include_image: bool = False,
) -> DetectionResult:
    frame = get_video_frame(video_path, frame_index)
    raw = detector.detect_frame(frame)

    spots = [
        SpotStatus(
            spot_id=s["spot_id"],
            occupied=s["occupied"],
            label="DOLU" if s["occupied"] else "BOS",
            coordinates=s["coordinates"],
        )
        for s in raw["spots"]
    ]

    occupied_count = sum(1 for s in spots if s.occupied)
    total = len(spots)
    rate = round(occupied_count / total, 4) if total > 0 else 0.0

    return DetectionResult(
        total_spots=total,
        occupied=occupied_count,
        empty=total - occupied_count,
        occupancy_rate=rate,
        vehicle_count=raw["vehicle_count"],
        spots=spots,
        frame_base64=(
            frame_to_base64(raw["annotated_frame"]) if include_image else None
        ),
        processed_at=datetime.now().isoformat(),
    )


# ─────────────────────────────────────────────────────────────────────────────
# Video metadata
# ─────────────────────────────────────────────────────────────────────────────

def get_video_metadata(video_path: str) -> dict:
    return get_video_info(video_path)


# ─────────────────────────────────────────────────────────────────────────────
# Tam video işleme
# ─────────────────────────────────────────────────────────────────────────────

def process_full_video(filename: str, skip_frames: int = 30) -> ProcessVideoResponse:
    # Önce videos/ klasörüne bak, sonra uploads/
    input_path = os.path.join(settings.VIDEO_DIR, filename)
    if not os.path.exists(input_path):
        input_path = os.path.join(settings.UPLOAD_DIR, filename)
    if not os.path.exists(input_path):
        raise FileNotFoundError(f"Video bulunamadı: {filename}")

    os.makedirs(settings.OUTPUT_DIR, exist_ok=True)
    output_filename = f"out_{filename}"
    output_path = os.path.join(settings.OUTPUT_DIR, output_filename)

    result = process_and_save_video(
        input_path=input_path,
        output_path=output_path,
        detector=detector,
        skip_frames=skip_frames,
    )

    return ProcessVideoResponse(
        message=f"Video işlendi. {result['processed_frames']} frame analiz edildi.",
        output_filename=output_filename,
        download_url=f"/api/v1/outputs/{output_filename}",
        total_frames=result["total_frames"],
        fps=result["fps"],
    )


# ─────────────────────────────────────────────────────────────────────────────
# SSE stream
# ─────────────────────────────────────────────────────────────────────────────

async def stream_analyze(
    video_path: str,
    interval_seconds: float = 10.0,
    include_image: bool = False,
):
    import json
    import asyncio

    info = get_video_info(video_path)
    fps = info["fps"]
    total_frames = info["total_frames"]
    duration = info["duration_seconds"]

    frame_step = int(fps * interval_seconds)
    if frame_step < 1:
        frame_step = 1

    current_frame = 0

    while current_frame < total_frames:
        try:
            result = analyze_frame(video_path, current_frame, include_image)
            result_dict = result.model_dump()
            result_dict["frame_index"] = current_frame
            result_dict["timestamp_seconds"] = round(current_frame / fps, 2)
            result_dict["video_duration"] = duration
            result_dict["progress_percent"] = round(
                (current_frame / total_frames) * 100, 1
            )
            yield f"data: {json.dumps(result_dict)}\n\n"
            await asyncio.sleep(0)
        except Exception as e:
            yield f"data: {json.dumps({'error': str(e), 'frame_index': current_frame})}\n\n"
            await asyncio.sleep(0)

        current_frame += frame_step

    yield f"data: {json.dumps({'status': 'completed', 'total_frames': total_frames})}\n\n"
