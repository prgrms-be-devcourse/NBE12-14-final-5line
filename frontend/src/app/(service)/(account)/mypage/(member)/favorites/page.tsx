import PhotoFooterLinks from '@/app/(service)/_components/PhotoFooterLinks';
import FavoritePlaces from './_components/FavoritePlaces/FavoritePlaces';

export default function Page() {
  return (
    <>
      <h1 className="mb-6 text-3xl font-extrabold tracking-tight">관심 장소</h1>
      <FavoritePlaces />
      <footer className="mt-8"><PhotoFooterLinks /></footer>
    </>
  );
}
