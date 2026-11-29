import { useEffect, useState } from 'react';
import {
  Button,
  Dialog,
  DialogActions,
  DialogBody,
  DialogContent,
  DialogSurface,
  DialogTitle,
  DialogTrigger,
  Field,
  Input,
  makeStyles,
  MessageBar,
  MessageBarBody,
  tokens,
} from '@fluentui/react-components';
import { DismissRegular, SaveRegular } from '@fluentui/react-icons';

const useStyles = makeStyles({
  surface: { maxWidth: '440px', borderRadius: tokens.borderRadiusLarge },
  form: { display: 'grid', gap: tokens.spacingVerticalL, minWidth: 'min(360px, 78vw)' },
  hint: { color: tokens.colorNeutralForeground3, fontSize: tokens.fontSizeBase200 },
  error: { marginTop: tokens.spacingVerticalS },
});

export function OfficeDialog({ office, open, onOpenChange, onSave }) {
  const styles = useStyles();
  const [roomNumber, setRoomNumber] = useState(office?.roomNumber ?? '');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setRoomNumber(office?.roomNumber ?? '');
    setError('');
  }, [office, open]);

  async function submit(event) {
    event.preventDefault();
    const normalized = roomNumber.trim();
    if (!normalized) {
      setError('Enter a room number before saving.');
      return;
    }
    setSaving(true);
    setError('');
    try {
      await onSave(office.officeId, normalized);
      onOpenChange(false);
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : 'Unable to save this office.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <Dialog open={open} onOpenChange={(_, data) => onOpenChange(data.open)}>
      <DialogSurface className={styles.surface}>
        <form className={styles.form} onSubmit={submit}>
          <DialogBody>
            <DialogTitle
              action={
                <DialogTrigger action="close">
                  <Button appearance="subtle" aria-label="Close update office dialog" icon={<DismissRegular />} />
                </DialogTrigger>
              }
            >
              Update {office?.roomNumber ?? 'office'}
            </DialogTitle>
            <DialogContent>
              <p className={styles.hint}>Update the room number only. Changes apply to the existing office record.</p>
              <Field
                label="Room number"
                validationState="warning"
                validationMessage="Room numbers must be unique."
                required
              >
                <Input
                  autoFocus
                  value={roomNumber}
                  onChange={(event) => setRoomNumber(event.target.value)}
                  placeholder="e.g. Room 204"
                  aria-label="Room number"
                />
              </Field>
              {error && (
                <MessageBar className={styles.error} intent="error">
                  <MessageBarBody>{error}</MessageBarBody>
                </MessageBar>
              )}
            </DialogContent>
            <DialogActions>
              <DialogTrigger action="close">
                <Button appearance="secondary" type="button">Cancel</Button>
              </DialogTrigger>
              <Button appearance="primary" icon={<SaveRegular />} type="submit" disabled={saving}>
                {saving ? 'Saving…' : 'Save changes'}
              </Button>
            </DialogActions>
          </DialogBody>
        </form>
      </DialogSurface>
    </Dialog>
  );
}
