import React from 'react';

export default function Spinner({ text = 'Loading…' }) {
  return (
    <div className="loading-center">
      <div className="spinner" />
      {text && <span>{text}</span>}
    </div>
  );
}
