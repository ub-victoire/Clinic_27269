import {
  Badge,
  Button,
  Table,
  TableBody,
  TableCell,
  TableHeader,
  TableHeaderCell,
  TableRow,
  Tooltip,
} from '@fluentui/react-components';
import { DeleteRegular, EditRegular } from '@fluentui/react-icons';

export function OfficeTable({ offices, onEdit, onDelete, deletingId }) {
  return (
    <div className="office-table-scroll">
      <Table aria-label="Office directory" size="small">
        <TableHeader>
          <TableRow>
            <TableHeaderCell>Room number</TableHeaderCell>
            <TableHeaderCell>Office ID</TableHeaderCell>
            <TableHeaderCell>Status</TableHeaderCell>
            <TableHeaderCell className="actions-heading">Actions</TableHeaderCell>
          </TableRow>
        </TableHeader>
        <TableBody>
          {offices.map((office) => (
            <TableRow key={office.officeId}>
              <TableCell><span className="room-name">{office.roomNumber}</span></TableCell>
              <TableCell><span className="office-id">#{office.officeId}</span></TableCell>
              <TableCell>
                <Badge
                  appearance="tint"
                  color={office.assigned ? 'informative' : 'success'}
                  className={office.assigned ? 'status-badge status-assigned' : 'status-badge status-available'}
                >
                  <span className="status-dot" />
                  {office.assigned ? 'Assigned' : 'Available'}
                </Badge>
              </TableCell>
              <TableCell>
                <div className="row-actions">
                  <Button
                    appearance="subtle"
                    icon={<EditRegular />}
                    onClick={() => onEdit(office)}
                    aria-label={`Update ${office.roomNumber}`}
                  >
                    Update
                  </Button>
                  {office.assigned ? (
                    <Tooltip content="An assigned office cannot be deleted" relationship="label">
                      <span>
                        <Button appearance="subtle" icon={<DeleteRegular />} disabled aria-label={`Delete ${office.roomNumber}`}>
                          Delete
                        </Button>
                      </span>
                    </Tooltip>
                  ) : (
                    <Button
                      appearance="subtle"
                      icon={<DeleteRegular />}
                      className="delete-action"
                      onClick={() => onDelete(office)}
                      disabled={deletingId === office.officeId}
                      aria-label={`Delete ${office.roomNumber}`}
                    >
                      {deletingId === office.officeId ? 'Deleting…' : 'Delete'}
                    </Button>
                  )}
                </div>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
