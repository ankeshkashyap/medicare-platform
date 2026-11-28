export default function Notice({ notice, onClose }) {
  if (!notice) return null;
  return (
    <div className={`notice notice-${notice.type}`} role="status">
      <span>{notice.text}</span>
      <button className="notice-close" onClick={onClose} aria-label="Close">
        &times;
      </button>
    </div>
  );
}
