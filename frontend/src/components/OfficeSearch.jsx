import {
  Button,
  Input,
  makeStyles,
  tokens,
} from '@fluentui/react-components';
import { DismissRegular, SearchRegular } from '@fluentui/react-icons';

const useStyles = makeStyles({
  toolbar: {
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: tokens.spacingHorizontalM,
    flexWrap: 'wrap',
  },
  search: { width: 'min(420px, 100%)' },
});

export function OfficeSearch({ value, onChange, onClear }) {
  const styles = useStyles();
  return (
    <div className={styles.toolbar}>
      <Input
        className={styles.search}
        contentBefore={<SearchRegular />}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        placeholder="Search by room number"
        aria-label="Search office room number"
        type="search"
      />
      {value && (
        <Button appearance="primary" icon={<DismissRegular />} onClick={onClear}>
          Clear search
        </Button>
      )}
    </div>
  );
}
