type Severity = 'success' | 'error' | 'info' | 'warning';

type NotificationListener = (message: string, severity: Severity) => void;

let listener: NotificationListener | null = null;

export const setNotificationListener = (l: NotificationListener) => {
  listener = l;
};

export const notify = {
  success: (msg: string) => listener?.(msg, 'success'),
  error: (msg: string) => listener?.(msg, 'error'),
  warning: (msg: string) => listener?.(msg, 'warning'),
  info: (msg: string) => listener?.(msg, 'info'),
};
