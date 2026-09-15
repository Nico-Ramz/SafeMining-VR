import { ApiError, extractBackendErrorInfo } from '../../shared/utils/errorExtractor';

export { ApiError };

export const handleResponse = async (response: Response) => {
  if (!response.ok) {
    let errorData: any = null;
    try {
      const contentType = response.headers.get("content-type");
      if (contentType && contentType.includes("application/json")) {
        errorData = await response.json();
      } else {
        errorData = await response.text();
      }
    } catch (parseError) {
      console.error("Error parsing response error body:", parseError);
    }

    const info = extractBackendErrorInfo(errorData);
    const message =
      info.fullMessage ||
      (typeof errorData === "string" && errorData.trim()
        ? errorData.trim()
        : `Error ${response.status}: ${response.statusText || "Solicitud fallida"}`);

    throw new ApiError(
      message,
      response.status,
      response.statusText,
      errorData,
      info.details
    );
  }

  const contentType = response.headers.get("content-type");
  if (contentType && contentType.includes("application/json")) {
    return response.json();
  } else {
    return response.text();
  }
};
