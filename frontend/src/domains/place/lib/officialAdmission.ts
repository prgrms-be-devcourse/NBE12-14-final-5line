import type { PlaceSummary, VerifiedPlacePrice } from '../types/placeApi.type';

type PublishedFare = {
  ticketName: string;
  amountKrw: number;
  ageBand?: string;
  dayType?: string;
  passengerCount?: number;
  useCount?: number;
  durationMinutes?: number;
  validFrom?: string;
  validUntil?: string;
  conditions?: string;
};
type Guide = { names: string[]; source: string; fares: PublishedFare[] };

const checkedAt = '2026-12-02';
const reviewBy = '2027-03-02';
const seatFares = (prices: [number, number][]): PublishedFare[] =>
  prices.map(([passengerCount, amountKrw]) => ({ ticketName: `${passengerCount}인승`, passengerCount, amountKrw }));
function rideFares(ticket: string, rates: [number, number][], ageBand?: string): PublishedFare[] {
  return rates.map(([useCount, amountKrw]) => ({ ticketName: ticket, useCount, amountKrw, ageBand }));
}

const rinkAdmission = (amountKrw: number, ageBand: string, dayType?: string, conditions?: string): PublishedFare =>
  ({ ticketName: '일일입장', ageBand, amountKrw, dayType, conditions });

const guides: Guide[] = [
  {
    names: ['목동 실내빙상장', '목동아이스링크(실내)'],
    source: 'https://www.mdicerink.com/mdicerink/guide/guide_01.html',
    fares: [
      rinkAdmission(4000, 'ADULT', 'WEEKDAY'), rinkAdmission(5200, 'ADULT', 'SATURDAY_HOLIDAY'),
      rinkAdmission(3500, 'YOUTH', 'WEEKDAY'), rinkAdmission(4500, 'YOUTH', 'SATURDAY_HOLIDAY'),
      rinkAdmission(3000, 'CHILD', 'WEEKDAY'), rinkAdmission(3900, 'CHILD', 'SATURDAY_HOLIDAY'),
    ],
  },
  {
    names: ['안양도시공사 빙상장', '안양실내빙상장'],
    source: 'https://www.auc.or.kr/bisan/board/read?boardManagementNo=8&boardNo=32998&menuLevel=2&menuNo=182',
    fares: [rinkAdmission(3500, 'ADULT', undefined, '2시간'),
      rinkAdmission(3000, '군인·청소년', undefined, '2시간'), rinkAdmission(2500, 'CHILD', undefined, '2시간')]
      .map(fare => ({ ...fare, validFrom: '2024-02-01' })),
  },
  {
    names: ['춘천송암레포츠타운빙상장', '춘천송암스포츠타운 빙상장'],
    source: 'https://www.cuc.or.kr/iceRink.do',
    fares: [rinkAdmission(4500, 'ADULT', undefined, '2시간'), rinkAdmission(3500, '미성년자', undefined, '2시간')],
  },
  {
    names: ['롯데월드 아이스링크'],
    source: 'https://adventure.lotteworld.com/icerink/price/info/single',
    fares: [
      rinkAdmission(15000, '일반', 'WEEKDAY'), rinkAdmission(18000, '일반', 'WEEKEND_HOLIDAY'),
      rinkAdmission(13000, 'CHILD', 'WEEKDAY', '2026년 기준 2014~2020년생'),
      rinkAdmission(15000, 'CHILD', 'WEEKEND_HOLIDAY', '2026년 기준 2014~2020년생'),
    ].map(fare => ({ ...fare, validUntil: '2026-12-31' })),
  },
  {
    names: ['광교복합체육센터(빙상장)'],
    source: 'https://news.suwon.go.kr/_Ext/news/viewPrint.php?reqIdx=202502081840445399',
    fares: [rinkAdmission(4000, 'ADULT'), rinkAdmission(3300, 'YOUTH'), rinkAdmission(2800, 'CHILD')],
  },
  {
    names: ['강화루지(강화씨사이드리조트)'],
    source: 'https://ganghwa-resort.co.kr/sub/use/use02.jsp',
    fares: [
      ...rideFares('루지·케이블카', [[1, 19000], [2, 31000], [3, 38000], [5, 50000]], '단독 탑승'),
      ...rideFares('루지·케이블카', [[1, 7000], [2, 14000], [3, 21000], [5, 35000]], '어린이 동반 탑승'),
    ],
  },
  {
    names: ['경주루지월드'],
    source: 'https://gyeongju-luge.kr/Usagefee',
    fares: [
      ...rideFares('루지', [[1, 18000]]),
      ...rideFares('루지·리프트', [[2, 27000], [3, 33000], [5, 38000]]),
    ],
  },
  {
    names: ['스카이라인 루지 부산'],
    source: 'https://busan.skylineluge.kr/pricing-packages/',
    fares: rideFares('루지·스카이라이드', [[3, 36000], [4, 39000], [5, 42000]], 'ADULT'),
  },
  {
    names: ['스카이라인 루지 통영'],
    source: 'https://tongyeong.skylineluge.kr/pricing-packages/',
    fares: [
      ...rideFares('루지·스카이라이드', [[3, 34000]], 'ADULT'),
      ...rideFares('루지·스카이라이드·사진 1장', [[4, 37000]], 'ADULT'),
      ...rideFares('루지·스카이라이드·사진 2장', [[5, 41000]], 'ADULT'),
    ],
  },
  {
    names: ['삼척 해양레일바이크'],
    source: 'https://oceanrailbike.com/sub/sub02_02.do',
    fares: seatFares([[2, 25000], [4, 35000]]),
  },
  {
    names: ['정선레일바이크'],
    source: 'https://www.railtrip.co.kr/kr/product_view.php?client_no=10',
    fares: seatFares([[2, 30000], [4, 40000]]),
  },
  {
    names: ['아산레일바이크'],
    source: 'https://www.railtrip.co.kr/kr/product_view.php?client_no=96',
    fares: seatFares([[2, 25000], [3, 29000], [4, 33000]]),
  },
  {
    names: ['클럽디 오아시스'],
    source: 'https://www.clubdoasis.com/guide/charge/',
    fares: [
      { ticketName: '워터파크·스파 통합권', amountKrw: 54000, validFrom: '2026-11-01', validUntil: '2026-12-18' },
      { ticketName: '워터파크·스파 통합권(종일)', amountKrw: 54000, validFrom: '2026-12-19', validUntil: '2027-02-28' },
    ],
  },
  {
    names: ['아쿠아필드 하남', '아쿠아필드 고양', '아쿠아필드 안성'],
    source: 'https://aquafield.co.kr/usage.html',
    fares: [
      { ticketName: '워터파크 이용권', ageBand: 'ADULT', amountKrw: 48000, conditions: '최대 6시간' },
      { ticketName: '워터파크 이용권', ageBand: 'CHILD', amountKrw: 38000, conditions: '최대 6시간 · 36개월~초등학생' },
      { ticketName: '멀티패스', ageBand: 'ADULT', amountKrw: 58000, conditions: '최대 9시간' },
      { ticketName: '멀티패스', ageBand: 'CHILD', amountKrw: 48000, conditions: '최대 9시간 · 36개월~초등학생' },
    ],
  },
  {
    names: ['파라다이스시티 씨메르'],
    source: 'https://www.p-city.com/front/reservation/reservationStep1To2?RP_SEQ=13364',
    fares: [
      { ticketName: '아쿠아스파권 · 평수기', ageBand: 'ADULT', amountKrw: 60000 },
      { ticketName: '아쿠아스파권 · 평수기', ageBand: 'CHILD', amountKrw: 50000 },
      { ticketName: '아쿠아스파권 · 성수기', ageBand: 'ADULT', amountKrw: 70000 },
      { ticketName: '아쿠아스파권 · 성수기', ageBand: 'CHILD', amountKrw: 60000 },
    ].map(fare => ({ ...fare, conditions: '비회원 · 최대 6시간 · 해당 시즌은 공식 예매 일정 기준',
      validFrom: '2026-12-01', validUntil: '2027-02-28' })),
  },
  {
    names: ['휘닉스 평창 스노우빌리지'],
    source: 'https://phoenixhnr.co.kr/static/pyeongchang/snowpark/sled-info',
    fares: [{
      ticketName: '스노우빌리지 종일권', amountKrw: 10000, ageBand: '대인·소인',
      validFrom: '2026-11-20', validUntil: '2026-12-03',
    }],
  },
  {
    names: ['곤지암리조트 눈썰매장'],
    source: 'https://www.konjiamresort.co.kr/funny/funnySleddingSlope.dev',
    fares: [
      { ticketName: '눈썰매 이용권', amountKrw: 26000, dayType: 'WEEKDAY' },
      { ticketName: '눈썰매 이용권', amountKrw: 29000, dayType: 'WEEKEND' },
    ].flatMap(fare => [
      { ...fare, durationMinutes: 120, validFrom: '2026-12-25', validUntil: '2027-02-09' },
      { ...fare, durationMinutes: 120, validFrom: '2027-02-10', validUntil: '2027-03-01' },
    ]),
  },
  {
    names: ['경주월드 스노우파크'],
    source: 'https://www.gjw.co.kr/Contents/contents.php?cmsNo=DA0300',
    fares: [
      { ticketName: '경주월드 종일권', ageBand: 'ADULT', amountKrw: 54000, conditions: '눈썰매장 운영일에 이용 포함' },
      { ticketName: '경주월드 종일권', ageBand: 'YOUTH', amountKrw: 47000, conditions: '눈썰매장 운영일에 이용 포함' },
      { ticketName: '경주월드 종일권', ageBand: 'CHILD', amountKrw: 39000, conditions: '눈썰매장 운영일에 이용 포함' },
    ],
  },
];

const guidesByPlace = new Map(guides.flatMap(guide => guide.names.map(name => [name, guide] as const)));

export function currentOfficialAdmission(place: Pick<PlaceSummary, 'name'>, today = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Seoul', year: 'numeric', month: '2-digit', day: '2-digit',
}).format(new Date())): VerifiedPlacePrice[] {
  const guide = guidesByPlace.get(place.name ?? '');
  if (!guide || today > reviewBy) return [];
  return guide.fares.filter(fare => (!fare.validFrom || today >= fare.validFrom) && (!fare.validUntil || today <= fare.validUntil))
    .map(fare => ({
      priceKind: 'ADMISSION', ticketName: fare.ticketName, priceType: 'NORMAL',
      ageBand: fare.ageBand ?? null, dayType: fare.dayType ?? null, seasonLabel: null,
      amountKrw: fare.amountKrw, freeOfCharge: fare.amountKrw === 0, priceUnit: fare.passengerCount ? 'VEHICLE' : 'PERSON',
      durationMinutes: fare.durationMinutes ?? null, useCount: fare.useCount ?? null, passengerCount: fare.passengerCount ?? null,
      equipmentType: null, equipmentIncluded: null, mandatoryExtraCost: null, residencyCondition: null,
      rawPriceText: null, additionalConditions: fare.conditions ?? null,
      sourceUrl: guide.source, verifiedAt: checkedAt, validFrom: fare.validFrom ?? null, validUntil: fare.validUntil ?? null,
    }));
}
