import { useEffect, useState } from "react";
import {
  approveRequest,
  createRequest,
  fetchHealth,
  fetchMaterials,
  fetchRequestDetail,
  fetchRequests,
  increaseQuantity,
} from "./api/requestsApi";

const INITIAL_FORM = {
  materialId: "1",
  departmentName: "",
  neededDate: "2026-12-24",
  quantity: "10",
};

const STATUS_LABELS = {
  PENDING: "Chờ duyệt",
  APPROVED: "Đã duyệt",
  ISSUED: "Đã xuất",
  REJECTED: "Từ chối",
};

const CATEGORY_LABELS = {
  OFFICE: "Văn phòng phẩm",
  CLEANING: "Vệ sinh",
  IT: "Thiết bị tin học",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [materials, setMaterials] = useState([]);
  const [requests, setRequests] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", month: "" });
  const [banner, setBanner] = useState(null);
  const [increaseTarget, setIncreaseTarget] = useState(null);
  const [newQuantityInput, setNewQuantityInput] = useState("");
  const [historyModal, setHistoryModal] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, requestsData, materialsData] = await Promise.all([
        fetchHealth(),
        fetchRequests(nextFilters),
        fetchMaterials(),
      ]);
      setToday(healthData.today);
      setRequests(requestsData.requests);
      setMaterials(materialsData.materials);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createRequest({ ...form, materialId: Number(form.materialId), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo yêu cầu #${data.request.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function handleApprove(request) {
    try {
      await approveRequest(request.id);
      setBanner({ type: "ok", text: `Đã duyệt yêu cầu #${request.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openIncreaseForm(request) {
    setIncreaseTarget(request);
    setNewQuantityInput(String(request.quantity + (request.material?.packSize || 1)));
  }

  async function handleIncreaseSubmit(event) {
    event.preventDefault();
    if (!increaseTarget) return;
    try {
      const data = await increaseQuantity(increaseTarget.id, Number(newQuantityInput));
      setBanner({
        type: "ok",
        text: `Đã tăng yêu cầu #${increaseTarget.id} lên ${data.request.quantity} (phí lần này: ${money(data.fee)})`,
      });
      setIncreaseTarget(null);
      await refreshList();
      if (historyModal?.request?.id === data.request.id) {
        setHistoryModal({ request: data.request, history: data.history });
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleOpenHistory(request) {
    try {
      const data = await fetchRequestDetail(request.id);
      setHistoryModal({ request: data.request, history: data.history || [] });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>StockRoom</h1>
      <div className="meta">Quản lý xuất kho vật tư · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Vật tư trong kho</h3>
        <table>
          <thead>
            <tr><th>ID</th><th>Vật tư</th><th>Loại</th><th>Quy cách</th><th>Đơn giá</th><th>Tồn kho</th></tr>
          </thead>
          <tbody>
            {materials.map((material) => (
              <tr key={material.id}>
                <td>{material.id}</td>
                <td>{material.name}</td>
                <td>{CATEGORY_LABELS[material.category] || material.category}</td>
                <td>{material.packSize} {material.unit}</td>
                <td>{money(material.unitPrice)}</td>
                <td>{material.stockQuantity} {material.unit}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="card">
        <h3>Tạo yêu cầu xuất kho</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.materialId} onChange={(e) => setForm({ ...form, materialId: e.target.value })}>
            {materials.map((material) => (
              <option key={material.id} value={material.id}>
                {material.name} (quy cách {material.packSize})
              </option>
            ))}
          </select>
          <input
            placeholder="Phòng ban"
            value={form.departmentName}
            onChange={(e) => setForm({ ...form, departmentName: e.target.value })}
          />
          <span />
          <label>
            Ngày cần <input type="date" value={form.neededDate} onChange={(e) => setForm({ ...form, neededDate: e.target.value })} />
          </label>
          <label>
            Số lượng <input type="number" min="1" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          </label>
          <button type="submit">Tạo yêu cầu</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <input
            type="month"
            aria-label="Lọc theo tháng"
            value={filters.month}
            onChange={(e) => changeFilter("month", e.target.value)}
          />
          {filters.month && (
            <button type="button" className="secondary" onClick={() => changeFilter("month", "")}>
              Tất cả tháng
            </button>
          )}
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Vật tư</th><th>Phòng ban</th><th>Ngày cần</th><th>Số lượng</th><th>Lần tăng</th><th>Tạm tính</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {requests.map((request) => (
              <tr key={request.id}>
                <td>{request.id}</td>
                <td>{request.material?.name}</td>
                <td>{request.departmentName}</td>
                <td>{request.neededDate}</td>
                <td>{request.quantity}</td>
                <td>{request.modifyCount}/3</td>
                <td>{money(request.baseAmount + request.addedAmount)}</td>
                <td>{STATUS_LABELS[request.status] || request.status}</td>
                <td className="actions-cell">
                  {request.status === "PENDING" && (
                    <button type="button" onClick={() => handleApprove(request)}>Duyệt</button>
                  )}
                  {(request.status === "PENDING" || request.status === "APPROVED") && (
                    <button type="button" className="secondary" onClick={() => openIncreaseForm(request)}>
                      Tăng SL
                    </button>
                  )}
                  <button type="button" className="secondary" onClick={() => handleOpenHistory(request)}>
                    Lịch sử
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {increaseTarget && (
        <div className="card">
          <h3>Tăng số lượng yêu cầu #{increaseTarget.id} ({increaseTarget.material?.name})</h3>
          <p className="meta">
            Hiện tại: {increaseTarget.quantity} · Quy cách: {increaseTarget.material?.packSize} · Tồn kho: {increaseTarget.material?.stockQuantity} · Đã tăng: {increaseTarget.modifyCount}/3 lần
          </p>
          <form className="filter-row" onSubmit={handleIncreaseSubmit}>
            <input
              type="number"
              min={increaseTarget.quantity + 1}
              value={newQuantityInput}
              onChange={(e) => setNewQuantityInput(e.target.value)}
              placeholder="Số lượng mới"
            />
            <button type="submit">Xác nhận tăng</button>
            <button type="button" className="secondary" onClick={() => setIncreaseTarget(null)}>Hủy</button>
          </form>
        </div>
      )}

      {historyModal && (
        <div className="card">
          <div className="card-header">
            <h3>Lịch sử tăng số lượng – Yêu cầu #{historyModal.request.id}</h3>
            <button type="button" className="secondary" onClick={() => setHistoryModal(null)}>Đóng</button>
          </div>
          <p className="meta">
            Tổng lần tăng (modifyCount): {historyModal.request.modifyCount} · Tổng phí tăng: {money(historyModal.request.addedAmount)}
          </p>
          {historyModal.history.length === 0 ? (
            <p className="meta">Chưa có bản ghi tăng số lượng trong lịch sử.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th><th>SL cũ</th><th>SL mới</th><th>Số thêm</th><th>Phí</th><th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyModal.history.map((item, idx) => (
                  <tr key={item.id}>
                    <td>{idx + 1}</td>
                    <td>{item.oldQuantity}</td>
                    <td>{item.newQuantity}</td>
                    <td>{item.addedQuantity}</td>
                    <td>{money(item.fee)}</td>
                    <td>{item.createdAt}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </div>
  );
}
