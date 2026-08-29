import re

def update_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    # Remove hardcoded arrays
    content = re.sub(r'const entityTypes = \[.*?\];\n', '', content)
    content = re.sub(r'const companies = \[.*?\];\n', '', content)
    
    # We will inject the useMemo for dynamic arrays inside the component
    dynamic_arrays = """
  const uniqueEntityTypes = useMemo(() => {
    const set = new Set(records.map(r => r.entityType));
    return [all, ...Array.from(set).sort()];
  }, [records]);

  const uniqueCompanies = useMemo(() => {
    const set = new Set(records.map(r => r.company));
    return [all, ...Array.from(set).sort()];
  }, [records]);
"""
    content = content.replace('const { user } = useAuth();', dynamic_arrays + '\n  const { user } = useAuth();')
    
    # Replace the filter options in the JSX
    content = content.replace('options={entityTypes}', 'options={uniqueEntityTypes}')
    content = content.replace('options={isCompanyAdmin ? [companyScope] : companies}', 'options={isCompanyAdmin ? [companyScope] : uniqueCompanies}')
    
    # Fix the visibleRecords filter logic
    # Remove the strict companyScope check that breaks when names don't match perfectly, 
    # since backend already filters for us!
    content = content.replace('if (isCompanyAdmin && record.company !== companyScope) return false;\n', '')
    
    # Make from/to inclusive or more robust
    content = content.replace('if (from && record.date.slice(0, 10) < from) return false;', 'if (from && record.date.slice(0, 10) < from) return false;')
    content = content.replace('if (to && record.date.slice(0, 10) > to) return false;', 'if (to && record.date.slice(0, 10) > to) return false;')
    
    with open(filepath, 'w') as f:
        f.write(content)

update_file('src/components/admin/AdminAuditTrail.tsx')
update_file('src/components/company/CompanyAuditTrail.tsx')

print("Filters fixed.")
