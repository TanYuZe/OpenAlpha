
interface SpinnerProps {
  text?: string;
}

export default function Spinner({ text = 'Loading…' }: SpinnerProps) {
  return (
    <div className="loading-center">
      <div className="spinner" />
      {text && <span>{text}</span>}
    </div>
  );
}
