"""
detection_routes.py  —  Aktif endpoint'ler
"""

import os

from fastapi import APIRouter, HTTPException, Query
from fastapi.responses import FileResponse, StreamingResponse

from backend.app.core.config import settings
from backend.app.models.response_model import (
    DetectionResult,
    HealthResponse,
    ProcessVideoResponse,
)
from backend.app.services.parking_service import (
    analyze_frame,
    get_video_metadata,
    process_full_video,
    stream_analyze,
)
from detection.parking_detection import detector

router = APIRouter(prefix="/api/v1", tags=["Parking Detection"])


# ─────────────────────────────────────────────────────────────────────────────
# Sağlık kontrolü
# ─────────────────────────────────────────────────────────────────────────────

@router.get("/health", response_model=HealthResponse, summary="Sistem sağlık durumu")
def health_check():
    return HealthResponse(
        status="ok",
        model_loaded=detector._initialized,
        total_spots=len(detector.spots),
        upload_dir_exists=os.path.isdir(settings.UPLOAD_DIR),
        output_dir_exists=os.path.isdir(settings.OUTPUT_DIR),
    )


# ─────────────────────────────────────────────────────────────────────────────
# Demo video — anlık frame analizi
# ─────────────────────────────────────────────────────────────────────────────

@router.get(
    "/detect/snapshot",
    response_model=DetectionResult,
    summary="Demo video üzerinden anlık frame analizi",
)
def detect_snapshot(
    frame: int = Query(0, ge=0, description="Analiz edilecek frame numarası"),
    with_image: bool = Query(False, description="Yanıta işlenmiş frame ekle (base64)"),
    video: str = Query("demo1.mp4", description="detection/videos/ altındaki dosya adı"),
):
    video_path = os.path.join(settings.VIDEO_DIR, video)
    if not os.path.exists(video_path):
        raise HTTPException(404, f"Video bulunamadı: {video}")
    try:
        return analyze_frame(video_path, frame, with_image)
    except (ValueError, FileNotFoundError) as exc:
        raise HTTPException(400, str(exc))


# ─────────────────────────────────────────────────────────────────────────────
# Video metadata
# ─────────────────────────────────────────────────────────────────────────────

@router.get("/videos/{filename}/info", summary="Video metadata")
def video_info(filename: str):
    path = os.path.join(settings.VIDEO_DIR, filename)
    if not os.path.exists(path):
        raise HTTPException(404, f"Video bulunamadı: {filename}")
    try:
        return get_video_metadata(path)
    except FileNotFoundError as exc:
        raise HTTPException(404, str(exc))


# ─────────────────────────────────────────────────────────────────────────────
# Videoyu tamamen işle (annotasyonlu çıktı oluştur)
# ─────────────────────────────────────────────────────────────────────────────

@router.post(
    "/process/{filename}",
    response_model=ProcessVideoResponse,
    summary="Videoyu işle — her frame'e YOLO annotasyonu çiz ve kaydet",
)
def process_video(
    filename: str,
    skip_frames: int = Query(
        30,
        ge=1,
        description="Her N. frame'i işle. 30fps video için: 30=saniyede 1, 15=saniyede 2",
    ),
):
    try:
        return process_full_video(filename, skip_frames)
    except FileNotFoundError as exc:
        raise HTTPException(404, str(exc))
    except Exception as exc:
        raise HTTPException(500, f"Video işleme hatası: {exc}")


# ─────────────────────────────────────────────────────────────────────────────
# İşlenmiş videoyu indir
# ─────────────────────────────────────────────────────────────────────────────

@router.get(
    "/outputs/{filename}",
    summary="İşlenmiş videoyu indir",
)
def download_output(filename: str):
    path = os.path.join(settings.OUTPUT_DIR, filename)
    if not os.path.exists(path):
        raise HTTPException(404, f"Çıktı dosyası bulunamadı: {filename}")
    return FileResponse(
        path=path,
        media_type="video/mp4",
        filename=filename,
        headers={"Content-Disposition": f"attachment; filename={filename}"},
    )


# ─────────────────────────────────────────────────────────────────────────────
# SSE stream — her N saniyede bir frame
# ─────────────────────────────────────────────────────────────────────────────

@router.get(
    "/detect/stream/{filename}",
    summary="Her N saniyede bir frame analiz et (SSE)",
)
async def detect_stream(
    filename: str,
    interval: float = Query(10.0, ge=1.0, description="Kaç saniyede bir analiz yapılsın"),
    include_image: bool = Query(False, description="Base64 görsel ekle"),
):
    path = os.path.join(settings.VIDEO_DIR, filename)
    if not os.path.exists(path):
        raise HTTPException(404, f"Video bulunamadı: {filename}")

    return StreamingResponse(
        stream_analyze(path, interval, include_image),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "X-Accel-Buffering": "no",
            "Connection": "keep-alive",
        },
    )
