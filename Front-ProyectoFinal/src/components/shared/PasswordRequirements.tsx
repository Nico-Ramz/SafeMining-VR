import { Check, X } from "lucide-react";
import { checkPasswordRequirements } from "../../shared/utils/passwordPolicy";

interface PasswordRequirementsProps {
  password: string;
}

export function PasswordRequirements({ password }: PasswordRequirementsProps) {
  const reqs = checkPasswordRequirements(password);

  const items = [
    { label: "Mínimo 8 caracteres", met: reqs.hasMinLength },
    { label: "Al menos una mayúscula (A-Z)", met: reqs.hasUppercase },
    { label: "Al menos una minúscula (a-z)", met: reqs.hasLowercase },
    { label: "Al menos un número (0-9)", met: reqs.hasDigit },
    { label: "Al menos un carácter especial (!@#$%^&*...)", met: reqs.hasSpecialChar },
  ];

  return (
    <div className="bg-gray-50 border border-gray-200 rounded-lg p-3 text-xs space-y-1.5 mt-2">
      <p className="font-semibold text-gray-700 mb-1">Requisitos de la contraseña:</p>
      <ul className="space-y-1">
        {items.map((item, i) => (
          <li
            key={i}
            className={`flex items-center gap-1.5 transition-colors ${
              item.met ? "text-green-600 font-medium" : "text-gray-500"
            }`}
          >
            {item.met ? (
              <Check size={13} className="text-green-600 flex-shrink-0" />
            ) : (
              <span className="w-3.5 h-3.5 flex items-center justify-center text-gray-400 font-bold">•</span>
            )}
            <span>{item.label}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
