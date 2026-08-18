import { toast } from "sonner";

export const setNotificationListener = () => {
  // Deprecated: No longer needed as we use Sonner directly
};

export const notify = {
  success: (msg: string) => toast.success(msg),
  error: (msg: string) => toast.error(msg),
  warning: (msg: string) => toast.warning(msg),
  info: (msg: string) => toast.info(msg),
};
