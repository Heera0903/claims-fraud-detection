import client from './client';

export const listCases = (params = {}) => client.get('/cases', { params });

export const getCase = (caseId) => client.get(`/cases/${caseId}`);

export const getCaseTimeline = (caseId) => client.get(`/cases/${caseId}/timeline`);

export const listInvestigators = () => client.get('/cases/investigators');

export const listCompletedAnalyses = () => client.get('/cases/analyses');

export const listAvailableProviders = (analysisId) =>
  client.get('/cases/available', { params: { analysisId } });

export const assignCase = (payload) => client.post('/cases', payload);

export const assignCasesBatch = (payload) => client.post('/cases/batch', payload);

export const startCase = (caseId) => client.post(`/cases/${caseId}/start`);

export const addNote = (caseId, content) =>
  client.post(`/cases/${caseId}/notes`, { content });

export const submitReport = (caseId, payload) =>
  client.post(`/cases/${caseId}/report`, payload);

export const approveCase = (caseId, comment = '') =>
  client.post(`/cases/${caseId}/approve`, { comment });

export const rejectCase = (caseId, comment) =>
  client.post(`/cases/${caseId}/reject`, { comment });

export const deleteCase = (caseId) => client.delete(`/cases/${caseId}`);

export const investigatorPerformance = () => client.get('/team/investigators');

export const teamActivity = (limit = 50) =>
  client.get('/team/activity', { params: { limit } });

export const listTeamMembers = () => client.get('/team/members');

export const addTeamMember = (investigatorId) =>
  client.post(`/team/members/${investigatorId}`);

export const removeTeamMember = (investigatorId) =>
  client.delete(`/team/members/${investigatorId}`);

export default {
  listCases,
  getCase,
  getCaseTimeline,
  listInvestigators,
  listCompletedAnalyses,
  listAvailableProviders,
  assignCase,
  assignCasesBatch,
  startCase,
  addNote,
  submitReport,
  approveCase,
  rejectCase,
  deleteCase,
  investigatorPerformance,
  teamActivity,
  listTeamMembers,
  addTeamMember,
  removeTeamMember
};
