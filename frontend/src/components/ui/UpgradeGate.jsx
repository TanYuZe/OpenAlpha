import React, { useState } from 'react';
import AuthModal from '../layout/AuthModal';

export default function UpgradeGate({ feature, description }) {
  const [showModal, setShowModal] = useState(false);

  return (
    <>
      <div className="upgrade-gate">
        <div className="upgrade-icon">🔒</div>
        <h2>{feature} requires PRO</h2>
        <p>{description}</p>
        <button className="btn btn-primary btn-lg" onClick={() => setShowModal(true)}>
          Upgrade to PRO
        </button>
      </div>
      {showModal && <AuthModal defaultTab="register" onClose={() => setShowModal(false)} />}
    </>
  );
}
