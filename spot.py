import cv2
import numpy as np

video_path = input("Video yolu: ").strip().strip('"')

cap = cv2.VideoCapture(video_path)
ret, frame = cap.read()
cap.release()

if not ret:
    print("Video acilamadi.")
    exit()

img = frame.copy()
points = []

def click(event, x, y, flags, param):
    if event == cv2.EVENT_LBUTTONDOWN:
        points.append((x, y))
        cv2.circle(img, (x, y), 6, (0, 0, 255), -1)
        cv2.circle(img, (x, y), 8, (255, 255, 255), 1)
        cv2.putText(img, str(len(points)), (x + 8, y - 8),
                    cv2.FONT_HERSHEY_SIMPLEX, 0.5, (0, 0, 255), 1)
        print(f"Nokta {len(points)}: ({x}, {y})")
        cv2.imshow("Spot Isaretleyici", img)

cv2.imshow("Spot Isaretleyici", img)
cv2.setMouseCallback("Spot Isaretleyici", click)
cv2.waitKey(0)
cv2.destroyAllWindows()

print("\nTum noktalar:")
for i, p in enumerate(points):
    print(f"  {i+1}: {p}")