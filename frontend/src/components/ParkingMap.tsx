import type { ParkingLevel, ParkingSpotAvailability, ParkingLayoutElement } from "../types";
import { layoutElementTypeLabel } from "../utils/labels";
interface ParkingMapProps {
  level: ParkingLevel;
  spots: ParkingSpotAvailability[];
  elements: ParkingLayoutElement[];
  selectedSpotId: string;
  canSelectSpot: (spot: ParkingSpotAvailability) => boolean;
  onSpotSelect: (spot: ParkingSpotAvailability) => void;
}

export function ParkingMap({ level, spots, elements, selectedSpotId, canSelectSpot, onSpotSelect }: ParkingMapProps) {
  const schemeWidth = Number(level.schemeWidth) || 1;
  const schemeHeight = Number(level.schemeHeight) || 1;

  return (
    <div
      className="parking-map"
      style={{ aspectRatio: `${schemeWidth} / ${schemeHeight}` }}
      aria-label={`Схема уровня ${level.name}`}
    >
      {level.backgroundImageUrl && <img src={level.backgroundImageUrl} alt="" className="parking-map__background" />}
      {elements.map((element) => {
        const left = (Number(element.x) / schemeWidth) * 100;
        const top = (Number(element.y) / schemeHeight) * 100;
        const width = (Number(element.displayWidth) / schemeWidth) * 100;
        const height = (Number(element.displayHeight) / schemeHeight) * 100;
        const label = element.label || layoutElementTypeLabel(element.elementType);

        return (
          <div
            key={element.id}
            title={label}
            className={`layout-element layout-element--${element.elementType.toLowerCase()}`}
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: `max(${width}%, 24px)`,
              height: `max(${height}%, 20px)`,
              transform: `translate(-50%, -50%) rotate(${element.rotationDeg}deg)`
            }}
          >
            <span>{label}</span>
          </div>
        );
      })}
      {spots.map((spot) => {
        const left = (Number(spot.x) / schemeWidth) * 100;
        const top = (Number(spot.y) / schemeHeight) * 100;
        const width = (Number(spot.displayWidth) / schemeWidth) * 100;
        const height = (Number(spot.displayHeight) / schemeHeight) * 100;
        const selected = selectedSpotId === spot.id;
        const selectable = canSelectSpot(spot);

        return (
          <button
            key={spot.id}
            type="button"
            title={`${spot.code}: ${spot.active ? "Активно (занятость не рассчитана)" : "Отключено"}`}
            className={`parking-spot parking-spot--${spot.availabilityStatus.toLowerCase()} ${
              selected ? "parking-spot--selected" : ""
            }`}
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: `max(${width}%, 18px)`,
              height: `max(${height}%, 32px)`,
              transform: `translate(-50%, -50%) rotate(${spot.rotationDeg}deg)`
            }}
            onClick={() => onSpotSelect(spot)}
            disabled={!selectable}
          >
            <span>{spot.code}</span>
          </button>
        );
      })}
    </div>
  );
}

