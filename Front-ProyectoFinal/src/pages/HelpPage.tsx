import { useAuth } from '../contexts/AuthContext';
import { HelpManagement } from '../components/admin/HelpManagement';
import { HelpCenter } from '../components/shared/HelpCenter';

export const HelpPage = () => {
  const { currentRole } = useAuth();

  if (currentRole === 'ROLE_ADMIN') {
    return <HelpManagement />;
  }

  return <HelpCenter />;
};

export default HelpPage;

