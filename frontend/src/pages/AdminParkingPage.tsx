import {
  DoorOpen,
  Layers,
  Loader2,
  Map,
  Maximize2,
  ParkingSquare,
  Plus,
  RefreshCw,
  RotateCcw,
  RotateCw,
  Route,
  Save,
  Trash2
} from "lucide-react";
import { FormEvent, MouseEvent as ReactMouseEvent, PointerEvent as ReactPointerEvent, useEffect, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { StatusMessage } from "../components/StatusMessage";
import type { LayoutElementType, ParkingLayout, ParkingLayoutElement, ParkingLevel, ParkingLot, ParkingSpot } from "../types";
import {
  LAYOUT_ELEMENT_TYPES,
  LEVEL_TYPES,
  PLACEMENT_TYPES,
  SPOT_TYPES,
  createEmptyLayoutElementForm,
  createEmptyLotForm,
  createEmptyLevelForm,
  createEmptySpotForm,
  createLayoutElementForm,
  createLotForm,
  createLevelForm,
  createSpotForm,
  toParkingLayoutElementRequest,
  toParkingLotRequest,
  toParkingLevelRequest,
  toParkingSpotRequest,
  validateLayoutElementForm,
  validateLotForm,
  validateLevelForm,
  validateSpotForm,
  type ParkingLayoutElementForm,
  type ParkingLotForm,
  type ParkingLevelForm,
  type ParkingSpotForm
} from "../utils/adminParking";
import { layoutElementTypeLabel, levelTypeLabel, placementTypeLabel, spotTypeLabel } from "../utils/labels";

interface AdminParkingPageProps {
  token: string;
  onUnauthorized: () => void;
}

type FormMode = "create" | "edit";
type DeleteTargetType = "lot" | "level" | "spot" | "element";
type EditorTarget = "spot" | "element";

type MapContextTarget =
  | { type: "canvas"; x: number; y: number }
  | { type: "spot"; spot: ParkingSpot }
  | { type: "element"; element: ParkingLayoutElement };

interface MapContextMenu {
  clientX: number;
  clientY: number;
  target: MapContextTarget;
}

interface DeleteTarget {
  type: DeleteTargetType;
  id: string;
  name: string;
}

export function AdminParkingPage({ token, onUnauthorized }: AdminParkingPageProps) {
  const [parkingLots, setParkingLots] = useState<ParkingLot[]>([]);
  const [selectedParkingLotId, setSelectedParkingLotId] = useState("");
  const [layout, setLayout] = useState<ParkingLayout>();
  const [lotMode, setLotMode] = useState<FormMode>("edit");
  const [selectedLevelId, setSelectedLevelId] = useState("");
  const [selectedSpotId, setSelectedSpotId] = useState("");
  const [selectedElementId, setSelectedElementId] = useState("");
  const [levelMode, setLevelMode] = useState<FormMode>("edit");
  const [spotMode, setSpotMode] = useState<FormMode>("create");
  const [elementMode, setElementMode] = useState<FormMode>("create");
  const [activeEditor, setActiveEditor] = useState<EditorTarget>("spot");
  const [showSpotDraft, setShowSpotDraft] = useState(false);
  const [showElementDraft, setShowElementDraft] = useState(false);
  const [lotForm, setLotForm] = useState<ParkingLotForm>(() => createEmptyLotForm());
  const [levelForm, setLevelForm] = useState<ParkingLevelForm>(() => createEmptyLevelForm());
  const [spotForm, setSpotForm] = useState<ParkingSpotForm>(() => createEmptySpotForm());
  const [elementForm, setElementForm] = useState<ParkingLayoutElementForm>(() => createEmptyLayoutElementForm());
  const [contextMenu, setContextMenu] = useState<MapContextMenu>();
  const [deleteTarget, setDeleteTarget] = useState<DeleteTarget>();
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();
  const [messageTone, setMessageTone] = useState<"error" | "success" | "info">("info");

  const selectedParkingLot = parkingLots.find((lot) => lot.id === selectedParkingLotId);
  const selectedLevel = layout?.levels.find((level) => level.id === selectedLevelId);
  const selectedSpot = selectedLevel?.spots.find((spot) => spot.id === selectedSpotId);
  const selectedElement = selectedLevel?.elements.find((element) => element.id === selectedElementId);
  const lotErrors = validateLotForm(lotForm);
  const levelErrors = validateLevelForm(levelForm);
  const spotErrors = validateSpotForm(spotForm);
  const elementErrors = validateLayoutElementForm(elementForm);

  async function loadParkingLots(nextParkingLotId = selectedParkingLotId) {
    setLoading(true);
    setMessage(undefined);

    try {
      const lots = await api.adminParkingLots(token);
      const nextLot =
        lots.find((lot) => lot.id === nextParkingLotId)
        ?? lots.find((lot) => lot.defaultLot)
        ?? lots[0];

      setParkingLots(lots);

      if (!nextLot) {
        setSelectedParkingLotId("");
        setLayout(undefined);
        setLotMode("create");
        setLotForm(createEmptyLotForm());
        setSelectedLevelId("");
        setSelectedSpotId("");
        setSelectedElementId("");
        setLevelForm(createEmptyLevelForm());
        setSpotForm(createEmptySpotForm());
        setElementForm(createEmptyLayoutElementForm());
        setShowSpotDraft(false);
        setShowElementDraft(false);
        return;
      }

      setSelectedParkingLotId(nextLot.id);
      setLotMode("edit");
      setLotForm(createLotForm(nextLot));
      await loadLayout(nextLot.id, selectedLevelId, selectedSpotId, selectedElementId, false);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function loadLayout(
    parkingLotId = selectedParkingLotId,
    nextLevelId = selectedLevelId,
    nextSpotId = selectedSpotId,
    nextElementId = selectedElementId,
    manageLoading = true
  ) {
    if (!parkingLotId) {
      setLayout(undefined);
      setSelectedLevelId("");
      setSelectedSpotId("");
      setSelectedElementId("");
      return;
    }

    if (manageLoading) {
      setLoading(true);
      setMessage(undefined);
    }

    try {
      const response = await api.adminParkingLotLayout(token, parkingLotId);
      const nextLevel = response.levels.find((level) => level.id === nextLevelId) ?? response.levels[0];
      const nextSpot = nextLevel?.spots.find((spot) => spot.id === nextSpotId);
      const nextElement = nextSpot ? undefined : nextLevel?.elements.find((element) => element.id === nextElementId);

      setLayout(response);
      setSelectedLevelId(nextLevel?.id ?? "");
      setSelectedSpotId(nextSpot?.id ?? "");
      setSelectedElementId(nextElement?.id ?? "");
      setLevelMode(nextLevel ? "edit" : "create");
      setSpotMode(nextSpot ? "edit" : "create");
      setElementMode(nextElement ? "edit" : "create");
      setActiveEditor(nextElement ? "element" : "spot");
      setLevelForm(nextLevel ? createLevelForm(nextLevel) : createEmptyLevelForm());
      setSpotForm(nextSpot ? createSpotForm(nextSpot) : createEmptySpotForm(nextLevel));
      setElementForm(nextElement ? createLayoutElementForm(nextElement) : createEmptyLayoutElementForm(nextLevel));
      setShowSpotDraft(false);
      setShowElementDraft(false);
    } catch (error) {
      handleError(error);
    } finally {
      if (manageLoading) {
        setLoading(false);
      }
    }
  }

  useEffect(() => {
    void loadParkingLots();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  useEffect(() => {
    if (!contextMenu) {
      return undefined;
    }

    function closeMenu() {
      setContextMenu(undefined);
    }

    function closeMenuByKeyboard(event: KeyboardEvent) {
      if (event.key === "Escape") {
        closeMenu();
      }
    }

    window.addEventListener("click", closeMenu);
    window.addEventListener("keydown", closeMenuByKeyboard);

    return () => {
      window.removeEventListener("click", closeMenu);
      window.removeEventListener("keydown", closeMenuByKeyboard);
    };
  }, [contextMenu]);

  function handleError(error: unknown) {
    if (error instanceof ApiClientError && error.status === 401) {
      onUnauthorized();
      return;
    }

    setMessageTone("error");
    setMessage(error instanceof ApiClientError ? error.message : "Не удалось выполнить запрос");
  }

  async function chooseParkingLot(parkingLotId: string) {
    const parkingLot = parkingLots.find((lot) => lot.id === parkingLotId);
    if (!parkingLot) {
      return;
    }

    setSelectedParkingLotId(parkingLot.id);
    setLotMode("edit");
    setLotForm(createLotForm(parkingLot));
    setMessage(undefined);
    await loadLayout(parkingLot.id, "", "", "");
  }

  function startNewParkingLot() {
    setSelectedParkingLotId("");
    setLayout(undefined);
    setLotMode("create");
    setLotForm(createEmptyLotForm());
    setSelectedLevelId("");
    setSelectedSpotId("");
    setSelectedElementId("");
    setLevelMode("create");
    setSpotMode("create");
    setElementMode("create");
    setActiveEditor("spot");
    setLevelForm(createEmptyLevelForm());
    setSpotForm(createEmptySpotForm());
    setElementForm(createEmptyLayoutElementForm());
    setShowSpotDraft(false);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function chooseLevel(level: ParkingLevel) {
    setSelectedLevelId(level.id);
    setSelectedSpotId("");
    setSelectedElementId("");
    setLevelMode("edit");
    setSpotMode("create");
    setElementMode("create");
    setActiveEditor("spot");
    setLevelForm(createLevelForm(level));
    setSpotForm(createEmptySpotForm(level));
    setElementForm(createEmptyLayoutElementForm(level));
    setShowSpotDraft(false);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function startNewLevel() {
    const nextSortOrder = layout?.levels.length ?? 0;
    setSelectedLevelId("");
    setSelectedSpotId("");
    setSelectedElementId("");
    setLevelMode("create");
    setSpotMode("create");
    setElementMode("create");
    setActiveEditor("spot");
    setLevelForm(createEmptyLevelForm(nextSortOrder));
    setSpotForm(createEmptySpotForm());
    setElementForm(createEmptyLayoutElementForm());
    setShowSpotDraft(false);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function chooseSpot(spot: ParkingSpot) {
    setSelectedSpotId(spot.id);
    setSelectedElementId("");
    setSpotMode("edit");
    setElementMode("create");
    setActiveEditor("spot");
    setSpotForm(createSpotForm(spot));
    setElementForm(createEmptyLayoutElementForm(selectedLevel));
    setShowSpotDraft(false);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function startNewSpot() {
    setSelectedSpotId("");
    setSelectedElementId("");
    setSpotMode("create");
    setElementMode("create");
    setActiveEditor("spot");
    setSpotForm(createEmptySpotForm(selectedLevel));
    setElementForm(createEmptyLayoutElementForm(selectedLevel));
    setShowSpotDraft(true);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function startNewSpotAt(x: number, y: number) {
    const nextForm = createEmptySpotForm(selectedLevel);
    setSelectedSpotId("");
    setSelectedElementId("");
    setSpotMode("create");
    setElementMode("create");
    setActiveEditor("spot");
    setSpotForm({ ...nextForm, x, y });
    setElementForm(createEmptyLayoutElementForm(selectedLevel));
    setShowSpotDraft(true);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function chooseElement(element: ParkingLayoutElement) {
    setSelectedElementId(element.id);
    setSelectedSpotId("");
    setElementMode("edit");
    setSpotMode("create");
    setActiveEditor("element");
    setElementForm(createLayoutElementForm(element));
    setSpotForm(createEmptySpotForm(selectedLevel));
    setShowSpotDraft(false);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function startNewElement(elementType: LayoutElementType = "ROAD") {
    setSelectedElementId("");
    setSelectedSpotId("");
    setElementMode("create");
    setSpotMode("create");
    setActiveEditor("element");
    setElementForm(createEmptyLayoutElementForm(selectedLevel, elementType));
    setSpotForm(createEmptySpotForm(selectedLevel));
    setShowSpotDraft(false);
    setShowElementDraft(true);
    setMessage(undefined);
  }

  function startNewElementAt(elementType: LayoutElementType, x: number, y: number) {
    const nextForm = createEmptyLayoutElementForm(selectedLevel, elementType);
    setSelectedElementId("");
    setSelectedSpotId("");
    setElementMode("create");
    setSpotMode("create");
    setActiveEditor("element");
    setElementForm({ ...nextForm, x, y });
    setSpotForm(createEmptySpotForm(selectedLevel));
    setShowSpotDraft(false);
    setShowElementDraft(true);
    setMessage(undefined);
  }

  async function saveLevel(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (!layout || levelErrors.length > 0) {
      setMessageTone("error");
      setMessage(levelErrors[0] ?? "Проверьте параметры уровня");
      return;
    }
    if (levelMode === "edit" && !selectedLevelId) {
      setMessageTone("error");
      setMessage("Выберите уровень");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const request = toParkingLevelRequest(levelForm);
      const savedLevel =
        levelMode === "create"
          ? await api.createParkingLevel(token, layout.parkingLotId, request)
          : await api.updateParkingLevel(token, selectedLevelId, request);

      setMessageTone("success");
      setMessage(levelMode === "create" ? "Уровень добавлен" : "Уровень обновлен");
      await loadLayout(selectedParkingLotId, savedLevel.id, selectedSpotId, selectedElementId);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function saveSpot(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    await persistSpot();
  }

  async function persistSpot() {
    if (!selectedLevel || spotErrors.length > 0) {
      setMessageTone("error");
      setMessage(spotErrors[0] ?? "Проверьте параметры места");
      return;
    }
    if (spotMode === "edit" && !selectedSpotId) {
      setMessageTone("error");
      setMessage("Выберите парковочное место");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const request = toParkingSpotRequest(spotForm);
      const savedSpot =
        spotMode === "create"
          ? await api.createParkingSpot(token, selectedLevel.id, request)
          : await api.updateParkingSpot(token, selectedSpotId, request);

      setMessageTone("success");
      setMessage(spotMode === "create" ? "Парковочное место добавлено" : "Парковочное место обновлено");
      await loadLayout(selectedParkingLotId, selectedLevel.id, savedSpot.id, "");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function saveElement(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    await persistElement();
  }

  async function persistElement() {
    if (!selectedLevel || elementErrors.length > 0) {
      setMessageTone("error");
      setMessage(elementErrors[0] ?? "Проверьте параметры элемента схемы");
      return;
    }
    if (elementMode === "edit" && !selectedElementId) {
      setMessageTone("error");
      setMessage("Выберите элемент схемы");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const request = toParkingLayoutElementRequest(elementForm);
      const savedElement =
        elementMode === "create"
          ? await api.createParkingLayoutElement(token, selectedLevel.id, request)
          : await api.updateParkingLayoutElement(token, selectedElementId, request);

      setMessageTone("success");
      setMessage(elementMode === "create" ? "Элемент схемы добавлен" : "Элемент схемы обновлен");
      await loadLayout(selectedParkingLotId, selectedLevel.id, "", savedElement.id);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function saveSpotFromContext(spot: ParkingSpot) {
    const form = selectedSpotId === spot.id ? spotForm : createSpotForm(spot);
    const errors = validateSpotForm(form);

    if (!selectedLevel || errors.length > 0) {
      setMessageTone("error");
      setMessage(errors[0] ?? "Проверьте параметры места");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const request = toParkingSpotRequest(form);
      await api.updateParkingSpot(token, spot.id, request);

      setMessageTone("success");
      setMessage("Парковочное место обновлено");
      setContextMenu(undefined);
      await loadLayout(selectedParkingLotId, selectedLevel.id, "", "");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function saveElementFromContext(element: ParkingLayoutElement) {
    const form = selectedElementId === element.id ? elementForm : createLayoutElementForm(element);
    const errors = validateLayoutElementForm(form);

    if (!selectedLevel || errors.length > 0) {
      setMessageTone("error");
      setMessage(errors[0] ?? "Проверьте параметры элемента схемы");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const request = toParkingLayoutElementRequest(form);
      await api.updateParkingLayoutElement(token, element.id, request);

      setMessageTone("success");
      setMessage("Элемент схемы обновлен");
      setContextMenu(undefined);
      await loadLayout(selectedParkingLotId, selectedLevel.id, "", "");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  function setMapPoint(x: number, y: number) {
    if (activeEditor === "element") {
      setElementForm((current) => ({
        ...current,
        x,
        y
      }));
      setShowElementDraft(elementMode === "create");
      return;
    }

    setSpotForm((current) => ({
      ...current,
      x,
      y
    }));
    setShowSpotDraft(spotMode === "create");
  }

  function updateSpotGeometry(spot: ParkingSpot, patch: Partial<ParkingSpotForm>, draft: boolean) {
    setActiveEditor("spot");
    setSelectedElementId("");
    setElementMode("create");
    setShowElementDraft(false);

    if (draft) {
      setSelectedSpotId("");
      setSpotMode("create");
      setSpotForm((current) => ({ ...current, ...patch }));
      setShowSpotDraft(true);
      return;
    }

    setSelectedSpotId(spot.id);
    setSpotMode("edit");
    setSpotForm((current) => (selectedSpotId === spot.id ? { ...current, ...patch } : { ...createSpotForm(spot), ...patch }));
    setShowSpotDraft(false);
  }

  function updateElementGeometry(
    element: ParkingLayoutElement,
    patch: Partial<ParkingLayoutElementForm>,
    draft: boolean
  ) {
    setActiveEditor("element");
    setSelectedSpotId("");
    setSpotMode("create");
    setShowSpotDraft(false);

    if (draft) {
      setSelectedElementId("");
      setElementMode("create");
      setElementForm((current) => ({ ...current, ...patch }));
      setShowElementDraft(true);
      return;
    }

    setSelectedElementId(element.id);
    setElementMode("edit");
    setElementForm((current) =>
      selectedElementId === element.id ? { ...current, ...patch } : { ...createLayoutElementForm(element), ...patch }
    );
    setShowElementDraft(false);
  }

  function duplicateSpot(spot: ParkingSpot) {
    const baseForm = createSpotForm(spot);
    const schemeWidth = Number(selectedLevel?.schemeWidth) || 1;
    const schemeHeight = Number(selectedLevel?.schemeHeight) || 1;
    const nextX = clampMapValue(baseForm.x + baseForm.displayWidth + 8, 0, schemeWidth);
    const nextY = clampMapValue(baseForm.y + 8, 0, schemeHeight);

    setSelectedSpotId("");
    setSelectedElementId("");
    setSpotMode("create");
    setElementMode("create");
    setActiveEditor("spot");
    setSpotForm({
      ...baseForm,
      code: createCopyCode(baseForm.code),
      x: nextX,
      y: nextY
    });
    setElementForm(createEmptyLayoutElementForm(selectedLevel));
    setShowSpotDraft(true);
    setShowElementDraft(false);
    setMessage(undefined);
  }

  function replaceContextMenuTarget(target: MapContextTarget) {
    setContextMenu((current) => (current ? { ...current, target } : current));
  }

  function rotateSpot(spot: ParkingSpot, delta: number) {
    const baseRotation = selectedSpotId === spot.id ? Number(spotForm.rotationDeg) : Number(spot.rotationDeg);
    const rotationDeg = roundSchemeValue(baseRotation + delta);

    updateSpotGeometry(spot, { rotationDeg }, false);
    replaceContextMenuTarget({ type: "spot", spot: { ...spot, rotationDeg } });
  }

  function toggleSpotActive(spot: ParkingSpot) {
    const active = selectedSpotId === spot.id ? !spotForm.active : !spot.active;

    updateSpotGeometry(spot, { active }, false);
    replaceContextMenuTarget({ type: "spot", spot: { ...spot, active } });
  }

  function rotateElement(element: ParkingLayoutElement, delta: number) {
    const baseRotation = selectedElementId === element.id ? Number(elementForm.rotationDeg) : Number(element.rotationDeg);
    const rotationDeg = roundSchemeValue(baseRotation + delta);

    updateElementGeometry(element, { rotationDeg }, false);
    replaceContextMenuTarget({ type: "element", element: { ...element, rotationDeg } });
  }

  function toggleElementActive(element: ParkingLayoutElement) {
    const active = selectedElementId === element.id ? !elementForm.active : !element.active;

    updateElementGeometry(element, { active }, false);
    replaceContextMenuTarget({ type: "element", element: { ...element, active } });
  }

  async function saveParkingLot(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    if (lotErrors.length > 0) {
      setMessageTone("error");
      setMessage(lotErrors[0] ?? "Проверьте параметры парковки");
      return;
    }
    if (lotMode === "edit" && !selectedParkingLotId) {
      setMessageTone("error");
      setMessage("Выберите парковку");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const request = toParkingLotRequest(lotForm);
      const savedParkingLot =
        lotMode === "create"
          ? await api.createParkingLot(token, request)
          : await api.updateParkingLot(token, selectedParkingLotId, request);

      setMessageTone("success");
      setMessage(lotMode === "create" ? "Парковка добавлена" : "Парковка обновлена");
      await loadParkingLots(savedParkingLot.id);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  function openDeleteTarget(target: DeleteTarget) {
    setDeleteTarget(target);
    setMessage(undefined);
  }

  function closeDeleteTarget() {
    setDeleteTarget(undefined);
  }

  async function deleteSelectedTarget() {
    if (!deleteTarget) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      if (deleteTarget.type === "lot") {
        await api.deleteParkingLot(token, deleteTarget.id);
        closeDeleteTarget();
        setMessageTone("success");
        setMessage("Парковка удалена");
        await loadParkingLots("");
      } else if (deleteTarget.type === "level") {
        await api.deleteParkingLevel(token, deleteTarget.id);
        closeDeleteTarget();
        setMessageTone("success");
        setMessage("Уровень удален");
        await loadLayout(selectedParkingLotId, "", "", "");
      } else if (deleteTarget.type === "spot") {
        await api.deleteParkingSpot(token, deleteTarget.id);
        closeDeleteTarget();
        setMessageTone("success");
        setMessage("Парковочное место удалено");
        await loadLayout(selectedParkingLotId, selectedLevelId, "", "");
      } else {
        await api.deleteParkingLayoutElement(token, deleteTarget.id);
        closeDeleteTarget();
        setMessageTone("success");
        setMessage("Элемент схемы удален");
        await loadLayout(selectedParkingLotId, selectedLevelId, "", "");
      }
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>Администрирование парковки</h1>
          <p>{layout ? `${layout.parkingLotName} · ${layout.levels.length} уров.` : "Схема парковки"}</p>
        </div>
        <button
          type="button"
          className="secondary-button"
          onClick={() => void loadParkingLots()}
          disabled={loading}
        >
          <RefreshCw size={16} />
          <span>Обновить</span>
        </button>
      </header>

      <StatusMessage message={message} tone={messageTone} />

      <section className="panel">
        <div className="panel-title panel-title--actions">
          <span>
            <Map size={18} />
            <h2>{lotMode === "create" ? "Новая парковка" : "Данные парковки"}</h2>
          </span>
          <div className="toolbar-actions">
            {lotMode === "edit" && selectedParkingLot && (
              <button
                type="button"
                className="icon-button icon-button--danger"
                title="Удалить парковку"
                onClick={() =>
                  openDeleteTarget({
                    type: "lot",
                    id: selectedParkingLot.id,
                    name: selectedParkingLot.name
                  })
                }
                disabled={loading}
              >
                <Trash2 size={16} />
              </button>
            )}
            <button type="button" className="secondary-button" onClick={startNewParkingLot} disabled={loading}>
              <Plus size={16} />
              <span>Новая парковка</span>
            </button>
          </div>
        </div>

        <div className="parking-lot-editor">
          <label>
            <span>Выбор парковки</span>
            <select
              value={selectedParkingLotId}
              onChange={(event) => void chooseParkingLot(event.target.value)}
              disabled={parkingLots.length === 0 || loading}
            >
              <option value="">Не выбрана</option>
              {parkingLots.map((lot) => (
                <option key={lot.id} value={lot.id}>
                  {lot.code} · {lot.name}
                </option>
              ))}
            </select>
          </label>

          <form className="form-grid" onSubmit={(event) => void saveParkingLot(event)}>
            <div className="form-row">
              <label>
                <span>Код</span>
                <input
                  value={lotForm.code}
                  onChange={(event) => setLotForm({ ...lotForm, code: event.target.value })}
                  aria-invalid={!lotForm.code.trim() ? "true" : "false"}
                  maxLength={64}
                  required
                />
              </label>
              <label>
                <span>Название</span>
                <input
                  value={lotForm.name}
                  onChange={(event) => setLotForm({ ...lotForm, name: event.target.value })}
                  aria-invalid={!lotForm.name.trim() ? "true" : "false"}
                  maxLength={255}
                  required
                />
              </label>
            </div>

            <label>
              <span>Адрес</span>
              <input
                value={lotForm.address}
                onChange={(event) => setLotForm({ ...lotForm, address: event.target.value })}
                maxLength={500}
              />
            </label>

            <div className="checkbox-row">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={lotForm.defaultLot}
                  onChange={(event) => setLotForm({ ...lotForm, defaultLot: event.target.checked })}
                />
                <span>По умолчанию</span>
              </label>

              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={lotForm.active}
                  onChange={(event) => setLotForm({ ...lotForm, active: event.target.checked })}
                />
                <span>Активна</span>
              </label>
            </div>

            <ValidationList errors={lotErrors} />

            <button
              type="submit"
              className="primary-button"
              disabled={loading || lotErrors.length > 0 || (lotMode === "edit" && !selectedParkingLot)}
            >
              {loading ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
              <span>{lotMode === "create" ? "Добавить парковку" : "Сохранить парковку"}</span>
            </button>
          </form>
        </div>
      </section>

      <div className="admin-toolbar">
        {layout && layout.levels.length > 0 ? (
          <div className="level-tabs" role="tablist" aria-label="Уровни парковки">
            {layout.levels.map((level) => (
              <button
                key={level.id}
                type="button"
                className={selectedLevelId === level.id ? "level-tab level-tab--active" : "level-tab"}
                onClick={() => chooseLevel(level)}
              >
                {level.name}
              </button>
            ))}
          </div>
        ) : (
          <span />
        )}
        <button type="button" className="secondary-button" onClick={startNewLevel} disabled={!layout || loading}>
          <Plus size={16} />
          <span>Уровень</span>
        </button>
      </div>

      <div className="admin-layout-grid">
        <section className="parking-map-panel">
          {selectedLevel ? (
            <AdminParkingMap
              level={selectedLevel}
              spots={selectedLevel.spots}
              elements={selectedLevel.elements ?? []}
              selectedSpotId={selectedSpotId}
              selectedElementId={selectedElementId}
              spotForm={spotForm}
              elementForm={elementForm}
              showSpotDraft={showSpotDraft}
              showElementDraft={showElementDraft}
              onSpotSelect={chooseSpot}
              onElementSelect={chooseElement}
              onPointSelect={setMapPoint}
              onSpotGeometryChange={updateSpotGeometry}
              onElementGeometryChange={updateElementGeometry}
              onContextMenu={setContextMenu}
            />
          ) : (
            <div className="empty-state">
              {levelMode === "create" ? "Новый уровень еще не сохранен" : "Создайте или выберите уровень парковки"}
            </div>
          )}
        </section>

        <aside className="admin-side">
          <section className="panel">
            <div className="panel-title panel-title--actions">
              <span>
                <Layers size={18} />
                <h2>{levelMode === "create" ? "Новый уровень" : "Параметры уровня"}</h2>
              </span>
              {levelMode === "edit" && selectedLevel && (
                <button
                  type="button"
                  className="icon-button icon-button--danger"
                  title="Удалить уровень"
                  onClick={() =>
                    openDeleteTarget({
                      type: "level",
                      id: selectedLevel.id,
                      name: selectedLevel.name
                    })
                  }
                  disabled={loading}
                >
                  <Trash2 size={16} />
                </button>
              )}
            </div>

            <form className="form-grid" onSubmit={(event) => void saveLevel(event)}>
              <div className="form-row">
                <label>
                  <span>Код</span>
                  <input
                    value={levelForm.code}
                    onChange={(event) => setLevelForm({ ...levelForm, code: event.target.value })}
                    aria-invalid={!levelForm.code.trim() ? "true" : "false"}
                    maxLength={64}
                    required
                  />
                </label>
                <label>
                  <span>Порядок</span>
                  <input
                    type="number"
                    min="0"
                    step="1"
                    value={levelForm.sortOrder}
                    onChange={(event) => setLevelForm({ ...levelForm, sortOrder: Number(event.target.value) })}
                  />
                </label>
              </div>

              <label>
                <span>Название</span>
                <input
                  value={levelForm.name}
                  onChange={(event) => setLevelForm({ ...levelForm, name: event.target.value })}
                  aria-invalid={!levelForm.name.trim() ? "true" : "false"}
                  maxLength={255}
                  required
                />
              </label>

              <label>
                <span>Тип уровня</span>
                <select
                  value={levelForm.levelType}
                  onChange={(event) =>
                    setLevelForm({ ...levelForm, levelType: event.target.value as ParkingLevelForm["levelType"] })
                  }
                >
                  {LEVEL_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {levelTypeLabel(type)}
                    </option>
                  ))}
                </select>
              </label>

              <div className="form-row">
                <label>
                  <span>Ширина схемы</span>
                  <input
                    type="number"
                    min="0.001"
                    step="0.001"
                    value={levelForm.schemeWidth}
                    onChange={(event) => setLevelForm({ ...levelForm, schemeWidth: Number(event.target.value) })}
                    aria-invalid={levelForm.schemeWidth <= 0 ? "true" : "false"}
                    required
                  />
                </label>
                <label>
                  <span>Высота схемы</span>
                  <input
                    type="number"
                    min="0.001"
                    step="0.001"
                    value={levelForm.schemeHeight}
                    onChange={(event) => setLevelForm({ ...levelForm, schemeHeight: Number(event.target.value) })}
                    aria-invalid={levelForm.schemeHeight <= 0 ? "true" : "false"}
                    required
                  />
                </label>
              </div>

              <label>
                <span>Фоновое изображение</span>
                <input
                  value={levelForm.backgroundImageUrl}
                  onChange={(event) => setLevelForm({ ...levelForm, backgroundImageUrl: event.target.value })}
                  maxLength={1000}
                />
              </label>

              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={levelForm.active}
                  onChange={(event) => setLevelForm({ ...levelForm, active: event.target.checked })}
                />
                <span>Активен</span>
              </label>

              <ValidationList errors={levelErrors} />

              <button type="submit" className="primary-button" disabled={loading || levelErrors.length > 0}>
                {loading ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
                <span>{levelMode === "create" ? "Добавить уровень" : "Сохранить уровень"}</span>
              </button>
            </form>
          </section>

          <section className="panel">
            <div className="panel-title panel-title--actions">
              <span>
                <ParkingSquare size={18} />
                <h2>{spotMode === "create" ? "Новое место" : `Место ${selectedSpot?.code ?? ""}`}</h2>
              </span>
              <div className="toolbar-actions">
                {spotMode === "edit" && selectedSpot && (
                  <button
                    type="button"
                    className="icon-button icon-button--danger"
                    title="Удалить место"
                    onClick={() =>
                      openDeleteTarget({
                        type: "spot",
                        id: selectedSpot.id,
                        name: selectedSpot.code
                      })
                    }
                    disabled={loading}
                  >
                    <Trash2 size={16} />
                  </button>
                )}
                <button type="button" className="icon-button" onClick={startNewSpot} disabled={!selectedLevel || loading}>
                  <Plus size={16} />
                </button>
              </div>
            </div>

            {selectedLevel ? (
              <form className="form-grid" onSubmit={(event) => void saveSpot(event)}>
                <div className="form-row">
                  <label>
                    <span>Код</span>
                    <input
                      value={spotForm.code}
                      onChange={(event) => setSpotForm({ ...spotForm, code: event.target.value })}
                      aria-invalid={!spotForm.code.trim() ? "true" : "false"}
                      maxLength={64}
                      required
                    />
                  </label>
                  <label>
                    <span>Зона</span>
                    <input
                      value={spotForm.zoneCode}
                      onChange={(event) => setSpotForm({ ...spotForm, zoneCode: event.target.value })}
                      maxLength={64}
                    />
                  </label>
                </div>

                <div className="form-row">
                  <label>
                    <span>Тип места</span>
                    <select
                      value={spotForm.spotType}
                      onChange={(event) =>
                        setSpotForm({ ...spotForm, spotType: event.target.value as ParkingSpotForm["spotType"] })
                      }
                    >
                      {SPOT_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {spotTypeLabel(type)}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    <span>Размещение</span>
                    <select
                      value={spotForm.placementType}
                      onChange={(event) =>
                        setSpotForm({
                          ...spotForm,
                          placementType: event.target.value as ParkingSpotForm["placementType"]
                        })
                      }
                    >
                      {PLACEMENT_TYPES.map((type) => (
                        <option key={type} value={type}>
                          {placementTypeLabel(type)}
                        </option>
                      ))}
                    </select>
                  </label>
                </div>

                <div className="form-row">
                  <NumberField
                    label="Ширина, м"
                    value={spotForm.widthMeters}
                    min={0.001}
                    onChange={(value) => setSpotForm({ ...spotForm, widthMeters: value })}
                  />
                  <NumberField
                    label="Длина, м"
                    value={spotForm.lengthMeters}
                    min={0.001}
                    onChange={(value) => setSpotForm({ ...spotForm, lengthMeters: value })}
                  />
                </div>

                <div className="form-row">
                  <NumberField label="X" value={spotForm.x} onChange={(value) => setSpotForm({ ...spotForm, x: value })} />
                  <NumberField label="Y" value={spotForm.y} onChange={(value) => setSpotForm({ ...spotForm, y: value })} />
                </div>

                <div className="form-row">
                  <NumberField
                    label="Ширина на схеме"
                    value={spotForm.displayWidth}
                    min={0.001}
                    onChange={(value) => setSpotForm({ ...spotForm, displayWidth: value })}
                  />
                  <NumberField
                    label="Высота на схеме"
                    value={spotForm.displayHeight}
                    min={0.001}
                    onChange={(value) => setSpotForm({ ...spotForm, displayHeight: value })}
                  />
                </div>

                <NumberField
                  label="Поворот, град."
                  value={spotForm.rotationDeg}
                  onChange={(value) => setSpotForm({ ...spotForm, rotationDeg: value })}
                />

                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={spotForm.active}
                    onChange={(event) => setSpotForm({ ...spotForm, active: event.target.checked })}
                  />
                  <span>Активно</span>
                </label>

                <ValidationList errors={spotErrors} />

                <button type="submit" className="primary-button" disabled={loading || spotErrors.length > 0}>
                  {loading ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
                  <span>{spotMode === "create" ? "Добавить место" : "Сохранить место"}</span>
                </button>
              </form>
            ) : (
              <div className="empty-state">Выберите уровень</div>
            )}
          </section>

          <section className="panel">
            <div className="panel-title panel-title--actions">
              <span>
                <Route size={18} />
                <h2>
                  {elementMode === "create"
                    ? "Новый элемент схемы"
                    : `${layoutElementTypeLabel(selectedElement?.elementType ?? elementForm.elementType)} ${
                        selectedElement?.label ?? ""
                      }`}
                </h2>
              </span>
              <div className="toolbar-actions">
                {elementMode === "edit" && selectedElement && (
                  <button
                    type="button"
                    className="icon-button icon-button--danger"
                    title="Удалить элемент схемы"
                    onClick={() =>
                      openDeleteTarget({
                        type: "element",
                        id: selectedElement.id,
                        name: selectedElement.label || layoutElementTypeLabel(selectedElement.elementType)
                      })
                    }
                    disabled={loading}
                  >
                    <Trash2 size={16} />
                  </button>
                )}
                <button
                  type="button"
                  className="icon-button"
                  onClick={() => startNewElement("ROAD")}
                  disabled={!selectedLevel || loading}
                  title="Добавить проезд"
                >
                  <Plus size={16} />
                </button>
              </div>
            </div>

            {selectedLevel ? (
              <form className="form-grid" onSubmit={(event) => void saveElement(event)}>
                <label>
                  <span>Тип элемента</span>
                  <select
                    value={elementForm.elementType}
                    onChange={(event) =>
                      setElementForm({
                        ...elementForm,
                        elementType: event.target.value as ParkingLayoutElementForm["elementType"]
                      })
                    }
                  >
                    {LAYOUT_ELEMENT_TYPES.map((type) => (
                      <option key={type} value={type}>
                        {layoutElementTypeLabel(type)}
                      </option>
                    ))}
                  </select>
                </label>

                <label>
                  <span>Подпись</span>
                  <input
                    value={elementForm.label}
                    onChange={(event) => setElementForm({ ...elementForm, label: event.target.value })}
                    maxLength={255}
                  />
                </label>

                <div className="form-row">
                  <NumberField
                    label="X"
                    value={elementForm.x}
                    onChange={(value) => setElementForm({ ...elementForm, x: value })}
                  />
                  <NumberField
                    label="Y"
                    value={elementForm.y}
                    onChange={(value) => setElementForm({ ...elementForm, y: value })}
                  />
                </div>

                <div className="form-row">
                  <NumberField
                    label="Ширина на схеме"
                    value={elementForm.displayWidth}
                    min={0.001}
                    onChange={(value) => setElementForm({ ...elementForm, displayWidth: value })}
                  />
                  <NumberField
                    label="Высота на схеме"
                    value={elementForm.displayHeight}
                    min={0.001}
                    onChange={(value) => setElementForm({ ...elementForm, displayHeight: value })}
                  />
                </div>

                <div className="form-row">
                  <NumberField
                    label="Поворот, град."
                    value={elementForm.rotationDeg}
                    onChange={(value) => setElementForm({ ...elementForm, rotationDeg: value })}
                  />
                  <NumberField
                    label="Порядок"
                    value={elementForm.sortOrder}
                    min={0}
                    onChange={(value) => setElementForm({ ...elementForm, sortOrder: value })}
                  />
                </div>

                <label className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={elementForm.active}
                    onChange={(event) => setElementForm({ ...elementForm, active: event.target.checked })}
                  />
                  <span>Активно</span>
                </label>

                <ValidationList errors={elementErrors} />

                <button type="submit" className="primary-button" disabled={loading || elementErrors.length > 0}>
                  {loading ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
                  <span>{elementMode === "create" ? "Добавить элемент" : "Сохранить элемент"}</span>
                </button>
              </form>
            ) : (
              <div className="empty-state">Выберите уровень</div>
            )}
          </section>
        </aside>
      </div>

      {contextMenu && selectedLevel && (
        <MapContextMenuView
          menu={contextMenu}
          saving={loading}
          onAddSpot={(x, y) => startNewSpotAt(x, y)}
          onAddElement={(type, x, y) => startNewElementAt(type, x, y)}
          onDuplicateSpot={duplicateSpot}
          onRotateSpot={rotateSpot}
          onToggleSpotActive={toggleSpotActive}
          onSaveSpot={(spot) => saveSpotFromContext(spot)}
          onDeleteSpot={(spot) =>
            openDeleteTarget({
              type: "spot",
              id: spot.id,
              name: spot.code
            })
          }
          onRotateElement={rotateElement}
          onToggleElementActive={toggleElementActive}
          onSaveElement={(element) => saveElementFromContext(element)}
          onDeleteElement={(element) =>
            openDeleteTarget({
              type: "element",
              id: element.id,
              name: element.label || layoutElementTypeLabel(element.elementType)
            })
          }
        />
      )}

      {deleteTarget && (
        <section className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal">
            <h2>{deleteTitle(deleteTarget.type)}</h2>
            <p>{deleteTarget.name}</p>
            <div className="modal-actions">
              <button type="button" className="secondary-button" onClick={closeDeleteTarget}>
                Закрыть
              </button>
              <button
                type="button"
                className="danger-button"
                onClick={() => void deleteSelectedTarget()}
                disabled={loading}
              >
                <Trash2 size={16} />
                <span>Удалить</span>
              </button>
            </div>
          </div>
        </section>
      )}
    </section>
  );
}

function deleteTitle(type: DeleteTargetType): string {
  const titles: Record<DeleteTargetType, string> = {
    lot: "Удаление парковки",
    level: "Удаление уровня",
    spot: "Удаление места",
    element: "Удаление элемента схемы"
  };

  return titles[type];
}

interface AdminParkingMapProps {
  level: ParkingLevel;
  spots: ParkingSpot[];
  elements: ParkingLayoutElement[];
  selectedSpotId: string;
  selectedElementId: string;
  spotForm: ParkingSpotForm;
  elementForm: ParkingLayoutElementForm;
  showSpotDraft: boolean;
  showElementDraft: boolean;
  onSpotSelect: (spot: ParkingSpot) => void;
  onElementSelect: (element: ParkingLayoutElement) => void;
  onPointSelect: (x: number, y: number) => void;
  onSpotGeometryChange: (spot: ParkingSpot, patch: Partial<ParkingSpotForm>, draft: boolean) => void;
  onElementGeometryChange: (
    element: ParkingLayoutElement,
    patch: Partial<ParkingLayoutElementForm>,
    draft: boolean
  ) => void;
  onContextMenu: (menu: MapContextMenu) => void;
}

type EditableSpot = ParkingSpot & { draft?: boolean };
type EditableElement = ParkingLayoutElement & { draft?: boolean };

type MapInteraction =
  | {
      type: "spot-move";
      spot: EditableSpot;
      draft: boolean;
      startX: number;
      startY: number;
      pointerX: number;
      pointerY: number;
    }
  | {
      type: "spot-resize";
      spot: EditableSpot;
      draft: boolean;
      startWidth: number;
      startHeight: number;
      pointerX: number;
      pointerY: number;
    }
  | {
      type: "spot-rotate";
      spot: EditableSpot;
      draft: boolean;
      centerX: number;
      centerY: number;
      startPointerAngle: number;
      startRotation: number;
    }
  | {
      type: "element-move";
      element: EditableElement;
      draft: boolean;
      startX: number;
      startY: number;
      pointerX: number;
      pointerY: number;
    }
  | {
      type: "element-resize";
      element: EditableElement;
      draft: boolean;
      startWidth: number;
      startHeight: number;
      pointerX: number;
      pointerY: number;
    }
  | {
      type: "element-rotate";
      element: EditableElement;
      draft: boolean;
      centerX: number;
      centerY: number;
      startPointerAngle: number;
      startRotation: number;
    };

const DRAFT_SPOT_ID = "__draft_spot__";
const DRAFT_ELEMENT_ID = "__draft_element__";

function AdminParkingMap({
  level,
  spots,
  elements,
  selectedSpotId,
  selectedElementId,
  spotForm,
  elementForm,
  showSpotDraft,
  showElementDraft,
  onSpotSelect,
  onElementSelect,
  onPointSelect,
  onSpotGeometryChange,
  onElementGeometryChange,
  onContextMenu
}: AdminParkingMapProps) {
  const schemeWidth = Number(level.schemeWidth) || 1;
  const schemeHeight = Number(level.schemeHeight) || 1;
  const [interaction, setInteraction] = useState<MapInteraction>();

  const renderedSpots: EditableSpot[] = spots.map((spot) =>
    selectedSpotId === spot.id
      ? {
          ...spot,
          ...spotForm,
          code: spotForm.code.trim() || spot.code,
          zoneCode: spotForm.zoneCode.trim() || undefined
        }
      : spot
  );
  const renderedElements: EditableElement[] = elements.map((element) =>
    selectedElementId === element.id
      ? {
          ...element,
          ...elementForm,
          label: elementForm.label.trim() || element.label
        }
      : element
  );

  if (showSpotDraft) {
    renderedSpots.push({
      id: DRAFT_SPOT_ID,
      code: spotForm.code.trim() || "Новое",
      zoneCode: spotForm.zoneCode.trim() || undefined,
      spotType: spotForm.spotType,
      placementType: spotForm.placementType,
      widthMeters: spotForm.widthMeters,
      lengthMeters: spotForm.lengthMeters,
      x: spotForm.x,
      y: spotForm.y,
      displayWidth: spotForm.displayWidth,
      displayHeight: spotForm.displayHeight,
      rotationDeg: spotForm.rotationDeg,
      active: spotForm.active,
      draft: true
    });
  }

  if (showElementDraft) {
    renderedElements.push({
      id: DRAFT_ELEMENT_ID,
      elementType: elementForm.elementType,
      label: elementForm.label.trim() || layoutElementTypeLabel(elementForm.elementType),
      x: elementForm.x,
      y: elementForm.y,
      displayWidth: elementForm.displayWidth,
      displayHeight: elementForm.displayHeight,
      rotationDeg: elementForm.rotationDeg,
      sortOrder: elementForm.sortOrder,
      active: elementForm.active,
      draft: true
    });
  }

  function handleMapClick(event: ReactMouseEvent<HTMLDivElement>) {
    const point = getMapPoint(event.currentTarget, event.clientX, event.clientY, schemeWidth, schemeHeight);
    onPointSelect(point.x, point.y);
  }

  function handleMapContextMenu(event: ReactMouseEvent<HTMLDivElement>) {
    event.preventDefault();
    event.stopPropagation();
    const point = getMapPoint(event.currentTarget, event.clientX, event.clientY, schemeWidth, schemeHeight);
    onContextMenu({
      clientX: event.clientX,
      clientY: event.clientY,
      target: {
        type: "canvas",
        x: point.x,
        y: point.y
      }
    });
  }

  function beginSpotMove(event: ReactPointerEvent<HTMLElement>, spot: EditableSpot) {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    const point = getMapPoint(event.currentTarget.closest(".parking-map") as HTMLElement, event.clientX, event.clientY, schemeWidth, schemeHeight);
    setInteraction({
      type: "spot-move",
      spot,
      draft: Boolean(spot.draft),
      startX: Number(spot.x),
      startY: Number(spot.y),
      pointerX: point.x,
      pointerY: point.y
    });
  }

  function beginSpotResize(event: ReactPointerEvent<HTMLElement>, spot: EditableSpot) {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    const point = getMapPoint(event.currentTarget.closest(".parking-map") as HTMLElement, event.clientX, event.clientY, schemeWidth, schemeHeight);
    setInteraction({
      type: "spot-resize",
      spot,
      draft: Boolean(spot.draft),
      startWidth: Number(spot.displayWidth),
      startHeight: Number(spot.displayHeight),
      pointerX: point.x,
      pointerY: point.y
    });
  }

  function beginSpotRotate(event: ReactPointerEvent<HTMLElement>, spot: EditableSpot) {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    const point = getMapPoint(event.currentTarget.closest(".parking-map") as HTMLElement, event.clientX, event.clientY, schemeWidth, schemeHeight);
    setInteraction({
      type: "spot-rotate",
      spot,
      draft: Boolean(spot.draft),
      centerX: Number(spot.x),
      centerY: Number(spot.y),
      startPointerAngle: angleDegFromCenter(Number(spot.x), Number(spot.y), point.x, point.y),
      startRotation: Number(spot.rotationDeg)
    });
  }

  function beginElementMove(event: ReactPointerEvent<HTMLElement>, element: EditableElement) {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    const point = getMapPoint(event.currentTarget.closest(".parking-map") as HTMLElement, event.clientX, event.clientY, schemeWidth, schemeHeight);
    setInteraction({
      type: "element-move",
      element,
      draft: Boolean(element.draft),
      startX: Number(element.x),
      startY: Number(element.y),
      pointerX: point.x,
      pointerY: point.y
    });
  }

  function beginElementResize(event: ReactPointerEvent<HTMLElement>, element: EditableElement) {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    const point = getMapPoint(event.currentTarget.closest(".parking-map") as HTMLElement, event.clientX, event.clientY, schemeWidth, schemeHeight);
    setInteraction({
      type: "element-resize",
      element,
      draft: Boolean(element.draft),
      startWidth: Number(element.displayWidth),
      startHeight: Number(element.displayHeight),
      pointerX: point.x,
      pointerY: point.y
    });
  }

  function beginElementRotate(event: ReactPointerEvent<HTMLElement>, element: EditableElement) {
    if (event.button !== 0) {
      return;
    }

    event.preventDefault();
    event.stopPropagation();
    event.currentTarget.setPointerCapture(event.pointerId);
    const point = getMapPoint(event.currentTarget.closest(".parking-map") as HTMLElement, event.clientX, event.clientY, schemeWidth, schemeHeight);
    setInteraction({
      type: "element-rotate",
      element,
      draft: Boolean(element.draft),
      centerX: Number(element.x),
      centerY: Number(element.y),
      startPointerAngle: angleDegFromCenter(Number(element.x), Number(element.y), point.x, point.y),
      startRotation: Number(element.rotationDeg)
    });
  }

  function updateInteraction(event: ReactPointerEvent<HTMLDivElement>) {
    if (!interaction) {
      return;
    }

    event.preventDefault();
    const point = getMapPoint(event.currentTarget, event.clientX, event.clientY, schemeWidth, schemeHeight);

    if (interaction.type === "spot-rotate") {
      const pointerAngle = angleDegFromCenter(interaction.centerX, interaction.centerY, point.x, point.y);
      const rawRotation = interaction.startRotation + pointerAngle - interaction.startPointerAngle;
      const rotationDeg = event.shiftKey ? snapRotation(rawRotation) : roundSchemeValue(rawRotation);
      onSpotGeometryChange(interaction.spot, { rotationDeg }, interaction.draft);
      return;
    }

    if (interaction.type === "element-rotate") {
      const pointerAngle = angleDegFromCenter(interaction.centerX, interaction.centerY, point.x, point.y);
      const rawRotation = interaction.startRotation + pointerAngle - interaction.startPointerAngle;
      const rotationDeg = event.shiftKey ? snapRotation(rawRotation) : roundSchemeValue(rawRotation);
      onElementGeometryChange(interaction.element, { rotationDeg }, interaction.draft);
      return;
    }

    const deltaX = point.x - interaction.pointerX;
    const deltaY = point.y - interaction.pointerY;

    if (interaction.type === "spot-move") {
      onSpotGeometryChange(
        interaction.spot,
        {
          x: clampMapValue(interaction.startX + deltaX, 0, schemeWidth),
          y: clampMapValue(interaction.startY + deltaY, 0, schemeHeight)
        },
        interaction.draft
      );
      return;
    }

    if (interaction.type === "spot-resize") {
      onSpotGeometryChange(
        interaction.spot,
        {
          displayWidth: Math.max(1, roundSchemeValue(interaction.startWidth + deltaX)),
          displayHeight: Math.max(1, roundSchemeValue(interaction.startHeight + deltaY))
        },
        interaction.draft
      );
      return;
    }

    if (interaction.type === "element-move") {
      onElementGeometryChange(
        interaction.element,
        {
          x: clampMapValue(interaction.startX + deltaX, 0, schemeWidth),
          y: clampMapValue(interaction.startY + deltaY, 0, schemeHeight)
        },
        interaction.draft
      );
      return;
    }

    onElementGeometryChange(
      interaction.element,
      {
        displayWidth: Math.max(1, roundSchemeValue(interaction.startWidth + deltaX)),
        displayHeight: Math.max(1, roundSchemeValue(interaction.startHeight + deltaY))
      },
      interaction.draft
    );
  }

  function finishInteraction() {
    setInteraction(undefined);
  }

  return (
    <div
      className="parking-map parking-map--admin"
      style={{ aspectRatio: `${schemeWidth} / ${schemeHeight}` }}
      aria-label={`Схема уровня ${level.name}`}
      onClick={handleMapClick}
      onContextMenu={handleMapContextMenu}
      onPointerMove={updateInteraction}
      onPointerUp={finishInteraction}
      onPointerCancel={finishInteraction}
    >
      {level.backgroundImageUrl && <img src={level.backgroundImageUrl} alt="" className="parking-map__background" />}
      {renderedElements.map((element) => {
        const left = (Number(element.x) / schemeWidth) * 100;
        const top = (Number(element.y) / schemeHeight) * 100;
        const width = (Number(element.displayWidth) / schemeWidth) * 100;
        const height = (Number(element.displayHeight) / schemeHeight) * 100;
        const selected = !element.draft && selectedElementId === element.id;
        const label = element.label || layoutElementTypeLabel(element.elementType);

        return (
          <button
            key={element.id}
            type="button"
            title={label}
            className={`layout-element layout-element--${element.elementType.toLowerCase()} ${
              selected ? "layout-element--selected" : ""
            } ${element.draft ? "layout-element--draft" : ""} ${element.active ? "" : "layout-element--inactive"}`}
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: `max(${width}%, 24px)`,
              height: `max(${height}%, 20px)`,
              transform: `translate(-50%, -50%) rotate(${element.rotationDeg}deg)`
            }}
            onPointerDown={(event) => beginElementMove(event, element)}
            onClick={(event) => {
              event.stopPropagation();
              if (!element.draft) {
                onElementSelect(element);
              }
            }}
            onContextMenu={(event) => {
              event.preventDefault();
              event.stopPropagation();
              if (!element.draft) {
                onContextMenu({
                  clientX: event.clientX,
                  clientY: event.clientY,
                  target: {
                    type: "element",
                    element
                  }
                });
              }
            }}
          >
            <span>{label}</span>
            <span
              className="map-resize-handle"
              title="Изменить размер"
              onPointerDown={(event) => beginElementResize(event, element)}
            >
              <Maximize2 size={10} />
            </span>
            {(selected || element.draft) && (
              <span
                className="map-rotate-handle"
                title="Повернуть мышью"
                onPointerDown={(event) => beginElementRotate(event, element)}
              >
                <RotateCw size={10} />
              </span>
            )}
          </button>
        );
      })}
      {renderedSpots.map((spot) => {
        const left = (Number(spot.x) / schemeWidth) * 100;
        const top = (Number(spot.y) / schemeHeight) * 100;
        const width = (Number(spot.displayWidth) / schemeWidth) * 100;
        const height = (Number(spot.displayHeight) / schemeHeight) * 100;
        const selected = !spot.draft && selectedSpotId === spot.id;

        return (
          <button
            key={spot.id}
            type="button"
            title={spot.code}
            className={`parking-spot parking-spot--${spot.active ? "available" : "inactive"} ${
              selected ? "parking-spot--selected" : ""
            } ${spot.draft ? "parking-spot--draft" : ""}`}
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: `max(${width}%, 18px)`,
              height: `max(${height}%, 32px)`,
              transform: `translate(-50%, -50%) rotate(${spot.rotationDeg}deg)`
            }}
            onPointerDown={(event) => beginSpotMove(event, spot)}
            onClick={(event) => {
              event.stopPropagation();
              if (!spot.draft) {
                onSpotSelect(spot);
              }
            }}
            onContextMenu={(event) => {
              event.preventDefault();
              event.stopPropagation();
              if (!spot.draft) {
                onContextMenu({
                  clientX: event.clientX,
                  clientY: event.clientY,
                  target: {
                    type: "spot",
                    spot
                  }
                });
              }
            }}
          >
            <span>{spot.code}</span>
            <span className="map-resize-handle" title="Изменить размер" onPointerDown={(event) => beginSpotResize(event, spot)}>
              <Maximize2 size={10} />
            </span>
            {(selected || spot.draft) && (
              <span className="map-rotate-handle" title="Повернуть мышью" onPointerDown={(event) => beginSpotRotate(event, spot)}>
                <RotateCw size={10} />
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
}

interface MapContextMenuViewProps {
  menu: MapContextMenu;
  saving: boolean;
  onAddSpot: (x: number, y: number) => void;
  onAddElement: (type: LayoutElementType, x: number, y: number) => void;
  onDuplicateSpot: (spot: ParkingSpot) => void;
  onRotateSpot: (spot: ParkingSpot, delta: number) => void;
  onToggleSpotActive: (spot: ParkingSpot) => void;
  onSaveSpot: (spot: ParkingSpot) => Promise<void>;
  onDeleteSpot: (spot: ParkingSpot) => void;
  onRotateElement: (element: ParkingLayoutElement, delta: number) => void;
  onToggleElementActive: (element: ParkingLayoutElement) => void;
  onSaveElement: (element: ParkingLayoutElement) => Promise<void>;
  onDeleteElement: (element: ParkingLayoutElement) => void;
}

function MapContextMenuView({
  menu,
  saving,
  onAddSpot,
  onAddElement,
  onDuplicateSpot,
  onRotateSpot,
  onToggleSpotActive,
  onSaveSpot,
  onDeleteSpot,
  onRotateElement,
  onToggleElementActive,
  onSaveElement,
  onDeleteElement
}: MapContextMenuViewProps) {
  function renderActions() {
    const target = menu.target;

    if (target.type === "canvas") {
      return (
        <>
          <button type="button" onClick={() => onAddSpot(target.x, target.y)}>
            <ParkingSquare size={15} />
            <span>Добавить место</span>
          </button>
          <button type="button" onClick={() => onAddElement("ROAD", target.x, target.y)}>
            <Route size={15} />
            <span>Добавить проезд</span>
          </button>
          <button type="button" onClick={() => onAddElement("ENTRY", target.x, target.y)}>
            <DoorOpen size={15} />
            <span>Добавить въезд</span>
          </button>
          <button type="button" onClick={() => onAddElement("EXIT", target.x, target.y)}>
            <DoorOpen size={15} />
            <span>Добавить выезд</span>
          </button>
        </>
      );
    }

    if (target.type === "spot") {
      return (
        <>
          <button type="button" onClick={() => onDuplicateSpot(target.spot)}>
            <Plus size={15} />
            <span>Копия рядом</span>
          </button>
          <button type="button" onClick={() => onRotateSpot(target.spot, -15)}>
            <RotateCcw size={15} />
            <span>Повернуть -15°</span>
          </button>
          <button type="button" onClick={() => onRotateSpot(target.spot, 15)}>
            <RotateCw size={15} />
            <span>Повернуть +15°</span>
          </button>
          <button type="button" onClick={() => onToggleSpotActive(target.spot)}>
            <ParkingSquare size={15} />
            <span>{target.spot.active ? "Отключить" : "Включить"}</span>
          </button>
          <button type="button" onClick={() => void onSaveSpot(target.spot)} disabled={saving}>
            {saving ? <Loader2 size={15} className="spin" /> : <Save size={15} />}
            <span>Сохранить</span>
          </button>
          <button type="button" className="map-context-menu__danger" onClick={() => onDeleteSpot(target.spot)}>
            <Trash2 size={15} />
            <span>Удалить</span>
          </button>
        </>
      );
    }

    return (
      <>
        <button type="button" onClick={() => onRotateElement(target.element, -15)}>
          <RotateCcw size={15} />
          <span>Повернуть -15°</span>
        </button>
        <button type="button" onClick={() => onRotateElement(target.element, 15)}>
          <RotateCw size={15} />
          <span>Повернуть +15°</span>
        </button>
        <button type="button" onClick={() => onToggleElementActive(target.element)}>
          <Route size={15} />
          <span>{target.element.active ? "Отключить" : "Включить"}</span>
        </button>
        <button type="button" onClick={() => void onSaveElement(target.element)} disabled={saving}>
          {saving ? <Loader2 size={15} className="spin" /> : <Save size={15} />}
          <span>Сохранить</span>
        </button>
        <button type="button" className="map-context-menu__danger" onClick={() => onDeleteElement(target.element)}>
          <Trash2 size={15} />
          <span>Удалить</span>
        </button>
      </>
    );
  }

  const style = {
    left: menu.clientX,
    top: menu.clientY
  };

  return (
    <div
      className="map-context-menu"
      style={style}
      onClick={(event) => event.stopPropagation()}
      onContextMenu={(event) => event.preventDefault()}
    >
      {renderActions()}
    </div>
  );
}

function getMapPoint(container: HTMLElement, clientX: number, clientY: number, schemeWidth: number, schemeHeight: number) {
  const rect = container.getBoundingClientRect();
  const x = ((clientX - rect.left) / rect.width) * schemeWidth;
  const y = ((clientY - rect.top) / rect.height) * schemeHeight;

  return {
    x: clampMapValue(x, 0, schemeWidth),
    y: clampMapValue(y, 0, schemeHeight)
  };
}

function roundSchemeValue(value: number): number {
  return Number(value.toFixed(3));
}

function snapRotation(value: number): number {
  return roundSchemeValue(Math.round(value / 15) * 15);
}

function angleDegFromCenter(centerX: number, centerY: number, pointerX: number, pointerY: number): number {
  return (Math.atan2(pointerY - centerY, pointerX - centerX) * 180) / Math.PI;
}

function clampMapValue(value: number, min: number, max: number): number {
  return roundSchemeValue(Math.min(Math.max(value, min), max));
}

function createCopyCode(code: string): string {
  const trimmedCode = code.trim() || "NEW";
  const copyCode = `${trimmedCode}_COPY`;

  return copyCode.length <= 64 ? copyCode : copyCode.slice(0, 64);
}

interface NumberFieldProps {
  label: string;
  value: number;
  min?: number;
  onChange: (value: number) => void;
}

function NumberField({ label, value, min, onChange }: NumberFieldProps) {
  return (
    <label>
      <span>{label}</span>
      <input
        type="number"
        min={min}
        step="0.001"
        value={Number.isNaN(value) ? "" : value}
        onChange={(event) => onChange(event.target.value === "" ? Number.NaN : Number(event.target.value))}
        aria-invalid={min !== undefined && value <= 0 ? "true" : "false"}
      />
    </label>
  );
}

function ValidationList({ errors }: { errors: string[] }) {
  if (errors.length === 0) {
    return null;
  }

  return (
    <div className="validation-list" role="alert">
      {errors.map((error) => (
        <span key={error}>{error}</span>
      ))}
    </div>
  );
}
