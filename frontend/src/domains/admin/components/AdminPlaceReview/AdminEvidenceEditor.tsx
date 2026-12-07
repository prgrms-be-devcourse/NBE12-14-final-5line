import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { updateAdminFact, updateAdminPrice, type AdminEvidence, type EvidenceUpdate } from '../../api/adminApi';
import { adminPlaceEvidenceQuery } from '../../queries/adminPlacesQuery';
import { placeSecondaryButton } from '../adminPlaceStyles';
import AdminEvidenceFields, { readEvidenceUpdate, type EvidenceSelection } from './AdminEvidenceFields';

type EditorProps = { placeId: number } & (
  | { fact: AdminEvidence['facts'][number]; price?: never }
  | { price: AdminEvidence['prices'][number]; fact?: never }
);

export default function AdminEvidenceEditor({ placeId, fact, price }: EditorProps) {
  const selection: EvidenceSelection = fact ? { kind: 'fact', record: fact } : { kind: 'price', record: price };
  const client = useQueryClient();
  const [open, setOpen] = useState(false);
  const [message, setMessage] = useState('');
  const [invalidValue, setInvalidValue] = useState(false);
  const save = useMutation({
    mutationFn: (change: EvidenceUpdate) => 'factChange' in change
      ? updateAdminFact(placeId, change.factChange.id, change.factChange.update)
      : updateAdminPrice(placeId, change.priceChange.id, change.priceChange.update),
    onSuccess: async () => {
      setOpen(false);
      setMessage('수정한 정보를 검수 대기로 저장했습니다. 검증 후 공개됩니다.');
      await client.invalidateQueries(adminPlaceEvidenceQuery(placeId));
      await client.invalidateQueries({ queryKey: ['places'] });
    },
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setInvalidValue(false);
    try {
      save.mutate(readEvidenceUpdate(new FormData(event.currentTarget), selection));
    } catch {
      setInvalidValue(true);
    }
  }

  return <div className="mt-3">
    <button type="button" className={placeSecondaryButton} onClick={() => {
      setOpen(!open);
      setMessage('');
      setInvalidValue(false);
      save.reset();
    }}>{open ? '수정 취소' : '내용 수정'}</button>
    {message && <p role="status" className="mt-2 text-sm text-emerald-700">{message}</p>}
    {open && <form className="mt-3 space-y-3" onSubmit={submit}>
      <AdminEvidenceFields selection={selection} />
      <button type="submit" className={placeSecondaryButton} disabled={save.isPending}>수정 저장</button>
      {(invalidValue || save.isError) && <p role="alert" className="text-sm text-red-700">
        저장하지 못했습니다. 값·출처·기간을 확인하세요.
      </p>}
    </form>}
  </div>;
}
