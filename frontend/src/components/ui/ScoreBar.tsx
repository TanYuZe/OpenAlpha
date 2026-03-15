import { scoreColor } from '../../utils/format';

interface ScoreBarProps {
  label: string;
  score: number;
}

export default function ScoreBar({ label, score }: ScoreBarProps) {
  const s = Number(score) || 0;
  const color = scoreColor(s);
  return (
    <div className="score-bar-wrap">
      <div className="score-bar-label">
        <span>{label}</span>
        <b>{s.toFixed(1)} / 10</b>
      </div>
      <div className="score-bar-track">
        <div
          className="score-bar-fill"
          style={{ width: `${s * 10}%`, background: color }}
        />
      </div>
    </div>
  );
}
