// @vitest-environment jsdom
import '../../../tests/setup-dom';
import { cleanup, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { afterEach, expect, it, vi } from 'vitest';
import InterestSettings from './InterestSettings';
import HomeRecommendations from './HomeRecommendations';
const calls=vi.hoisted(()=>({get:vi.fn(),save:vi.fn(),recommend:vi.fn()}));
vi.mock('./api',()=>({getInterests:calls.get,saveInterests:calls.save,getRecommendations:calls.recommend}));
vi.mock('@/domains/member/queries/currentMemberQuery',()=>({currentMemberQuery:{queryKey:['member','me'],queryFn:async()=>({id:1,nickname:'회원'})}}));
vi.mock('@/domains/place/components/PlaceCardBody',()=>({default:({place}:{place:{name:string}})=><p>{place.name}</p>}));
vi.mock('@/app/(service)/places/detail/_components/FavoritePlaceButton',()=>({default:()=>null}));
afterEach(()=>{cleanup();vi.clearAllMocks();});
function mount(element:React.ReactNode){const client=new QueryClient({defaultOptions:{queries:{retry:false}}});render(<QueryClientProvider client={client}>{element}</QueryClientProvider>);return client;}
it('관심 종목을 다중 선택하여 저장하고 추천 캐시를 갱신한다',async()=>{
  calls.get.mockResolvedValue({availableCategories:[{id:1,name:'스키'},{id:2,name:'워터파크'}],categoryIds:[1]});
  calls.save.mockResolvedValue({availableCategories:[{id:1,name:'스키'},{id:2,name:'워터파크'}],categoryIds:[1,2]});
  const client=mount(<InterestSettings/>);const user=userEvent.setup();await user.click(await screen.findByRole('button',{name:'워터파크'}));await user.click(screen.getByRole('button',{name:'관심 종목 저장'}));
  await screen.findByText('관심 종목을 저장했습니다.');expect(calls.save.mock.calls[0][0]).toEqual([1,2]);
  expect(client.getQueryData(['member-interests',1])).toMatchObject({categoryIds:[1,2]});
});
it('위치 권한 거부 시 거리 없이 추천하고 보완 유형을 표시한다',async()=>{
  calls.get.mockResolvedValue({availableCategories:[],categoryIds:[]});
  calls.recommend.mockResolvedValue({items:[{id:7,name:'테스트 장소',category:'스키',reasons:['방문 후기가 있는 장소'],recommendationType:'POPULAR_FALLBACK'}],hasInterests:false,personalized:false});
  Object.defineProperty(navigator,'geolocation',{configurable:true,value:{getCurrentPosition:(_ok:unknown,error:()=>void)=>error()}});
  mount(<HomeRecommendations/>);const user=userEvent.setup();await screen.findByText('테스트 장소');await user.click(screen.getByRole('button',{name:'내 위치로 추천'}));
  expect(await screen.findByText('위치를 사용하지 않고 추천합니다.')).toBeTruthy();
  expect(screen.getByText('다른 종목도 둘러보기')).toBeTruthy();
  await waitFor(()=>expect(calls.recommend).toHaveBeenCalled());
});
