interface CrowMarkProps {
  className?: string;
}

export function CrowMark({ className = 'w-7 h-7' }: CrowMarkProps) {
  return (
    <img
      src="/crow-logo.png"
      alt="Crow Client logo"
      referrerPolicy="no-referrer"
      className={`object-contain select-none pointer-events-none ${className}`}
    />
  );
}
