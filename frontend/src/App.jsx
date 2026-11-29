import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  Divider,
  FluentProvider,
  MessageBar,
  MessageBarActions,
  MessageBarBody,
  ProgressBar,
  Skeleton,
  SkeletonItem,
  Tab,
  TabList,
  Text,
  Title1,
  Title3,
  Toolbar,
  createDarkTheme,
  createLightTheme,
  makeStyles,
  tokens,
} from '@fluentui/react-components';
import {
  ArrowClockwiseRegular,
  BuildingRegular,
  CalendarLtrRegular,
  CheckmarkCircleRegular,
  CircleRegular,
  DarkThemeRegular,
  HomeRegular,
  LightbulbRegular,
  SearchRegular,
  WeatherSunnyRegular,
} from '@fluentui/react-icons';
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion';
import { OfficeDialog } from './components/OfficeDialog.jsx';
import { OfficeSearch } from './components/OfficeSearch.jsx';
import { OfficeTable } from './components/OfficeTable.jsx';
import { officeApi } from './services/officeApi.js';
import { doctorApi } from './services/doctorApi.js';
import { appointmentApi } from './services/appointmentApi.js';
import { getPreviewState, setPreviewState } from './api/previewState.js';

const brandRamp = {
  10: '#061F29', 20: '#092F3D', 30: '#0B4052', 40: '#0D4F67',
  50: '#0F5B78', 60: '#1C6C88', 70: '#2B7D98', 80: '#3D8EA7',
  90: '#55A0B7', 100: '#72B2C5', 110: '#91C4D2', 120: '#B1D6E0',
  130: '#CDE5EC', 140: '#E1F0F4', 150: '#EFF7F9', 160: '#F7FBFC',
};
const lightTheme = createLightTheme(brandRamp);
const darkTheme = createDarkTheme(brandRamp);
lightTheme.fontFamilyBase = '"Geist", "Segoe UI Variable", system-ui, sans-serif';
darkTheme.fontFamilyBase = lightTheme.fontFamilyBase;

const useStyles = makeStyles({
  app: {
    minHeight: '100vh',
    backgroundColor: tokens.colorNeutralBackground2,
    color: tokens.colorNeutralForeground1,
  },
});

function useThemeMode() {
  const [mode, setMode] = useState(() => localStorage.getItem('app-theme') || 'system');
  const [systemDark, setSystemDark] = useState(() => window.matchMedia('(prefers-color-scheme: dark)').matches);
  useEffect(() => {
    const media = window.matchMedia('(prefers-color-scheme: dark)');
    const update = (event) => setSystemDark(event.matches);
    media.addEventListener('change', update);
    return () => media.removeEventListener('change', update);
  }, []);
  const isDark = mode === 'dark' || (mode === 'system' && systemDark);
  function toggle() {
    const next = isDark ? 'light' : 'dark';
    localStorage.setItem('app-theme', next);
    setMode(next);
  }
  return { isDark, toggle };
}

function StatusIndicator({ error, loading }) {
  if (loading) return <Badge appearance="tint" color="informative">Loading offices…</Badge>;
  if (error) return <Badge appearance="tint" color="danger">Office data unavailable</Badge>;
  return (
    <Badge appearance="tint" color="success" className="api-badge">
      <span className="status-dot" /> Preview data
    </Badge>
  );
}

function LoadingRows() {
  return (
    <div className="loading-rows" aria-label="Loading offices">
      <ProgressBar />
      {[1, 2, 3].map((row) => (
        <div className="skeleton-row" key={row}>
          <Skeleton aria-hidden="true">
            <SkeletonItem size={24} />
          </Skeleton>
          <Skeleton aria-hidden="true">
            <SkeletonItem size={20} />
          </Skeleton>
          <Skeleton aria-hidden="true">
            <SkeletonItem size={24} shape="circular" />
          </Skeleton>
        </div>
      ))}
    </div>
  );
}

function DoctorsView() {
  const [doctors, setDoctors] = useState([]);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setDoctors(await doctorApi.listDoctors());
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : 'Unable to load doctors.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = doctors.filter((doctor) =>
    (doctor.fullName || '').toLowerCase().includes(query.trim().toLowerCase())
  );

  return (
    <Card className="directory-card" appearance="outline">
      <CardHeader
        header={<Text weight="semibold">Doctor directory</Text>}
        description={<Text className="table-caption">Search doctors and review office assignments.</Text>}
        action={<Badge appearance="tint" color="brand">{doctors.length} total</Badge>}
      />
      <Divider />
      <div className="directory-body">
        <div className="preview-search">
          <SearchRegular />
          <input
            type="search"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search doctor name"
            aria-label="Search doctor name"
          />
        </div>
        {error && <MessageBar intent="error"><MessageBarBody>{error}</MessageBarBody></MessageBar>}
        {loading ? <ProgressBar /> : (
          <div className="office-table-scroll">
            <table>
              <thead><tr><th>Name</th><th>Doctor ID</th><th>Office</th></tr></thead>
              <tbody>
                {filtered.map((doctor) => (
                  <tr key={doctor.doctorId}>
                    <td className="room-name">{doctor.fullName}</td>
                    <td className="office-id">{doctor.doctorId}</td>
                    <td>{doctor.office ? doctor.office.roomNumber : 'Unassigned'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </Card>
  );
}

function AppointmentsView() {
  const [appointments, setAppointments] = useState([]);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setAppointments(await appointmentApi.listAppointments());
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : 'Unable to load appointments.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function changeStatus(appointment, status) {
    setError('');
    try {
      await appointmentApi.updateStatus(appointment.appointmentId, status);
      await load();
    } catch (actionError) {
      setError(actionError instanceof Error ? actionError.message : 'Unable to update appointment.');
    }
  }

  const filtered = appointments.filter((appointment) =>
    `${appointment.patient?.fullName || ''} ${appointment.doctor?.fullName || ''} ${appointment.reason || ''}`
      .toLowerCase()
      .includes(query.trim().toLowerCase())
  );

  return (
    <Card className="directory-card" appearance="outline">
      <CardHeader
        header={<Text weight="semibold">Appointments</Text>}
        description={<Text className="table-caption">Review patient visits and update appointment status.</Text>}
        action={<Badge appearance="tint" color="brand">{appointments.length} total</Badge>}
      />
      <Divider />
      <div className="directory-body">
        <div className="preview-search">
          <SearchRegular />
          <input
            type="search"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search patient, doctor, or reason"
            aria-label="Search appointments"
          />
        </div>
        {error && <MessageBar intent="error"><MessageBarBody>{error}</MessageBarBody></MessageBar>}
        {loading ? <ProgressBar /> : (
          <div className="office-table-scroll">
            <table>
              <thead><tr><th>Date</th><th>Patient</th><th>Doctor</th><th>Status</th><th>Actions</th></tr></thead>
              <tbody>
                {filtered.map((appointment) => (
                  <tr key={appointment.appointmentId}>
                    <td>{appointment.date}</td>
                    <td className="room-name">{appointment.patient?.fullName || 'Unknown'}</td>
                    <td>{appointment.doctor?.fullName || 'Unknown'}</td>
                    <td><Badge appearance="tint" color="informative">{appointment.status}</Badge></td>
                    <td>
                      <div className="row-actions">
                        {appointment.status !== 'COMPLETED' && appointment.status !== 'CANCELLED' && (
                          <Button size="small" onClick={() => changeStatus(appointment, 'COMPLETED')}>Complete</Button>
                        )}
                        {appointment.status !== 'CANCELLED' && appointment.status !== 'COMPLETED' && (
                          <Button size="small" appearance="subtle" onClick={() => changeStatus(appointment, 'CANCELLED')}>Cancel</Button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </Card>
  );
}

function EmptyState({ onReset }) {
  return (
    <div className="empty-state">
      <div className="empty-icon"><BuildingRegular /></div>
      <Title3>No offices found</Title3>
      <Text>Clear your search or refresh the office directory to try again.</Text>
      <Button appearance="primary" icon={<ArrowClockwiseRegular />} onClick={onReset}>
        Refresh office directory
      </Button>
    </div>
  );
}

function OfficesApp() {
  const styles = useStyles();
  const { isDark, toggle } = useThemeMode();
  const reduceMotion = useReducedMotion();
  const [activeTab, setActiveTab] = useState('offices');
  const [offices, setOffices] = useState([]);
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedOffice, setSelectedOffice] = useState(null);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);
  const [previewState, setPreview] = useState(getPreviewState);

  const loadOffices = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setOffices(await officeApi.listOffices());
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : 'Unable to load offices.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadOffices();
  }, [loadOffices, refreshKey, previewState]);

  const filteredOffices = useMemo(() => {
    const normalized = query.trim().toLowerCase();
    return normalized
      ? offices.filter((office) => office.roomNumber.toLowerCase().includes(normalized))
      : offices;
  }, [offices, query]);

  async function saveOffice(id, roomNumber) {
    await officeApi.updateOffice(id, { roomNumber });
    await loadOffices();
  }

  async function deleteOffice(office) {
    if (!window.confirm(`Delete ${office.roomNumber}? This action cannot be undone.`)) return;
    setDeletingId(office.officeId);
    setError('');
    try {
      await officeApi.deleteOffice(office.officeId);
      await loadOffices();
    } catch (deleteError) {
      setError(deleteError instanceof Error ? deleteError.message : 'Unable to delete this office.');
    } finally {
      setDeletingId(null);
    }
  }

  function changePreviewState(nextState) {
    setPreviewState(nextState);
    setPreview(nextState);
  }

  return (
    <FluentProvider theme={isDark ? darkTheme : lightTheme}>
      <div className={styles.app}>
        <header className="app-header">
          <Toolbar className="header-toolbar" aria-label="Clinic Administration">
            <div className="brand-lockup">
              <span className="brand-mark"><BuildingRegular /></span>
              <Text weight="semibold">Clinic Administration</Text>
            </div>
            <div className="header-actions">
              <StatusIndicator error={error} loading={loading} />
              <Button
                appearance="subtle"
                icon={isDark ? <WeatherSunnyRegular /> : <DarkThemeRegular />}
                onClick={toggle}
                aria-label={`Switch to ${isDark ? 'light' : 'dark'} theme`}
                title={`Switch to ${isDark ? 'light' : 'dark'} theme`}
              />
            </div>
          </Toolbar>
        </header>
        <nav className="primary-nav" aria-label="Primary navigation">
          <TabList
            selectedValue={activeTab}
            size="small"
            onTabSelect={(_, data) => setActiveTab(data.value)}
          >
            <Tab value="offices" icon={<HomeRegular />}>Offices</Tab>
            <Tab value="doctors" icon={<BuildingRegular />}>Doctors</Tab>
            <Tab value="appointments" icon={<CalendarLtrRegular />}>Appointments</Tab>
          </TabList>
        </nav>
        <main className="page-main">
          {activeTab === 'offices' ? (
            <>
          <motion.section
            className="welcome-panel"
            initial={reduceMotion ? false : { opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.24 }}
            aria-labelledby="welcome-title"
          >
            <svg className="hero-mesh" aria-hidden="true" viewBox="0 0 800 400" preserveAspectRatio="none">
              <defs>
                <radialGradient id="mesh-a" cx="0%" cy="0%" r="80%">
                  <stop offset="0%" stopColor="#2AA198" stopOpacity=".5" />
                  <stop offset="100%" stopColor="#2AA198" stopOpacity="0" />
                </radialGradient>
                <radialGradient id="mesh-b" cx="100%" cy="100%" r="80%">
                  <stop offset="0%" stopColor="#0F5B78" stopOpacity=".5" />
                  <stop offset="100%" stopColor="#0F5B78" stopOpacity="0" />
                </radialGradient>
              </defs>
              <rect width="800" height="400" fill="url(#mesh-a)" />
              <rect width="800" height="400" fill="url(#mesh-b)" />
            </svg>
            <div className="welcome-content">
              <div className="eyebrow"><span /> CLINIC OPERATIONS</div>
              <Title1 id="welcome-title">Office directory</Title1>
              <Text className="welcome-copy">
                Keep room assignments clear, searchable, and ready for the care team.
              </Text>
              <div className="welcome-actions">
                <Button
                  appearance="primary"
                  icon={<SearchRegular />}
                  onClick={() => document.querySelector('[aria-label="Search office room number"]')?.focus()}
                >
                  Find a room
                </Button>
                <Button
                  appearance="subtle"
                  className="hero-secondary"
                  icon={<ArrowClockwiseRegular />}
                  onClick={() => setRefreshKey((key) => key + 1)}
                >
                  Refresh directory
                </Button>
              </div>
            </div>
            <div className="hero-ornament" aria-hidden="true"><BuildingRegular /></div>
          </motion.section>

          <div className="section-heading">
            <div className="section-title-group">
              <div className="section-icon"><BuildingRegular /></div>
              <div>
                <Title3>Offices</Title3>
                <Text className="section-hint">
                  {loading ? 'Updating room assignments…' : `${filteredOffices.length} ${filteredOffices.length === 1 ? 'room' : 'rooms'} shown`}
                </Text>
              </div>
            </div>
            <Button appearance="secondary" icon={<ArrowClockwiseRegular />} onClick={() => setRefreshKey((key) => key + 1)}>
              Refresh
            </Button>
          </div>

          <Card className="directory-card" appearance="outline">
            <CardHeader
              header={<Text weight="semibold">Office assignments</Text>}
              description={<Text className="table-caption">Search rooms and manage their current assignments.</Text>}
              action={<Badge appearance="tint" color="brand">{offices.length} total</Badge>}
            />
            <Divider />
            <div className="directory-body">
              <OfficeSearch value={query} onChange={setQuery} onClear={() => setQuery('')} />
              {error && (
                <MessageBar intent="error" className="error-banner">
                  <MessageBarBody>{error}</MessageBarBody>
                  <MessageBarActions>
                    <Button appearance="primary" icon={<ArrowClockwiseRegular />} onClick={() => setRefreshKey((key) => key + 1)}>
                      Retry loading offices
                    </Button>
                  </MessageBarActions>
                </MessageBar>
              )}
              {loading ? (
                <LoadingRows />
              ) : filteredOffices.length === 0 ? (
                <EmptyState onReset={() => { setQuery(''); setRefreshKey((key) => key + 1); }} />
              ) : (
                <AnimatePresence mode="wait" initial={false}>
                  <motion.div
                    key={refreshKey + query}
                    initial={reduceMotion ? false : { opacity: 0, y: 8 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={reduceMotion ? undefined : { opacity: 0 }}
                    transition={{ duration: 0.18 }}
                  >
                    <OfficeTable
                      offices={filteredOffices}
                      onEdit={(office) => { setSelectedOffice(office); setDialogOpen(true); }}
                      onDelete={deleteOffice}
                      deletingId={deletingId}
                    />
                  </motion.div>
                </AnimatePresence>
              )}
            </div>
          </Card>

          <Card className="operations-note" appearance="filled-alternative">
            <CheckmarkCircleRegular />
            <div>
              <Text weight="semibold">Assignment-aware controls</Text>
              <Text className="operations-copy">Assigned rooms are protected from deletion. Room number is the only editable office field.</Text>
            </div>
            <CircleRegular className="note-mark" />
          </Card>
            </>
          ) : activeTab === 'doctors' ? (
            <>
              <div className="section-heading">
                <div className="section-title-group">
                  <div className="section-icon"><BuildingRegular /></div>
                  <div><Title3>Doctors</Title3><Text className="section-hint">Live directory and office assignments</Text></div>
                </div>
              </div>
              <DoctorsView />
            </>
          ) : (
            <>
              <div className="section-heading">
                <div className="section-title-group">
                  <div className="section-icon"><CalendarLtrRegular /></div>
                  <div><Title3>Appointments</Title3><Text className="section-hint">Live visits and status management</Text></div>
                </div>
              </div>
              <AppointmentsView />
            </>
          )}
        </main>
        <footer className="app-footer">
          <Divider />
          <div className="footer-line">
            <Text size={200}>Clinic Administration · Office management</Text>
            <Text size={200}>Room data is managed by the clinic API</Text>
          </div>
        </footer>

        <OfficeDialog
          office={selectedOffice}
          open={dialogOpen}
          onOpenChange={setDialogOpen}
          onSave={saveOffice}
        />
        {import.meta.env.DEV && (
          <aside className="preview-switcher" aria-label="Preview data state">
            <LightbulbRegular />
            <label htmlFor="preview-state">Preview</label>
            <select id="preview-state" value={previewState} onChange={(event) => changePreviewState(event.target.value)}>
              <option value="data">Data</option>
              <option value="loading">Loading</option>
              <option value="empty">Empty</option>
              <option value="error">Error</option>
            </select>
          </aside>
        )}
      </div>
    </FluentProvider>
  );
}

export function App() {
  return <OfficesApp />;
}
