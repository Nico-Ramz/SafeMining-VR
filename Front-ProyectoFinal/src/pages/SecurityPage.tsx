import { useState } from 'react';
import { Shield } from 'lucide-react';
import { colors } from '../components/shared';
import { AdminUsersScreen } from '../components/admin/AdminUsersScreen';
import { RolesScreen } from '../components/admin/RolesScreen';
import { PermissionsScreen } from '../components/admin/PermissionsScreen';
import { EndpointsScreen } from '../components/admin/EndpointsScreen';
import { FrontendPathsScreen } from '../components/admin/FrontendPathsScreen';

export function SecurityPage() {
  const [activeTab, setActiveTab] = useState('cuentas');

  const tabs = [
    { id: 'cuentas', label: 'Cuentas' },
    { id: 'roles', label: 'Roles' },
    { id: 'permisos', label: 'Permisos' },
    { id: 'endpoints', label: 'Endpoints' },
    { id: 'rutas', label: 'Rutas UI' }
  ];

  return (
    <div className="flex flex-col h-full">
      <div className="flex items-center gap-3 mb-6">
        <div className="p-2.5 rounded-xl bg-blue-50 text-blue-600">
          <Shield size={24} />
        </div>
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Seguridad</h1>
          <p className="text-sm text-gray-500">Gestión de cuentas, roles, permisos y endpoints</p>
        </div>
      </div>

      <div className="flex gap-1 mb-6 p-1 bg-white rounded-xl border w-fit" style={{ borderColor: colors.border }}>
        {tabs.map(tab => (
          <button
            key={tab.id}
            onClick={() => setActiveTab(tab.id)}
            className="px-4 py-2 rounded-lg text-sm font-medium transition-colors"
            style={{ 
              backgroundColor: activeTab === tab.id ? colors.primary : "transparent", 
              color: activeTab === tab.id ? "white" : colors.textSecondary 
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <div className="flex-1 min-h-0">
        {activeTab === 'cuentas' && <AdminUsersScreen showCompanyFilter={true} />}
        {activeTab === 'roles' && <RolesScreen />}
        {activeTab === 'permisos' && <PermissionsScreen />}
        {activeTab === 'endpoints' && <EndpointsScreen />}
        {activeTab === 'rutas' && <FrontendPathsScreen />}
      </div>
    </div>
  );
}