import PlacePhoto from './PlacePhoto/PlacePhoto';
import { compactPlaceAddress, visibleCardPrice } from '../lib/placeCardDisplay';
import type { PlaceSummary } from '../types/placeApi.type';
export default function PlaceCardBody({place,category='전체'}:{place:PlaceSummary;category?:string}) {
  const price=visibleCardPrice(place.pricePreview,category);
  return <><div className="outpick-cardPhoto aspect-[4/3] overflow-hidden rounded-[14px] bg-[#F5F6F8] [&>div]:h-full [&>div]:aspect-auto"><PlacePhoto place={place} category={category}/></div><div className="pt-3"><p className="truncate text-[13px] text-[#717586]">{compactPlaceAddress(place.address)}</p><h2 className="mt-1 line-clamp-2 break-words text-[17px]/6 font-semibold tracking-[-.4px] text-[#17172B]">{place.name}</h2>{category!=='전체'&&<p className="mt-1 text-xs text-[#717586]">{category}</p>}{price&&<p className="mt-2 text-[13px] font-medium text-[#17172B]">{price}</p>}</div></>;
}
