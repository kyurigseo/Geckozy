import { getGuideContext } from '../../api/guide'
import './GuideSpeciesTitle.scss'

// 제목 이미지에 "크레스티드 게코"가 그려져 있어서, 다른 종일 때만 같은 모양의 글씨로 바꿔 보여줘요.
// 크레스티드 게코(또는 종을 아직 모를 때)는 원래 이미지를 그대로 써요.
const IMAGE_SPECIES = '크레스티드 게코'

export default function GuideSpeciesTitle({ className, image, text }) {
  const speciesName = getGuideContext().lizardDraft?.speciesName

  if (!speciesName || speciesName === IMAGE_SPECIES) {
    return <img className={className} src={image} alt="" />
  }

  return (
    <p
      className={`${className} guide-species-title`}
      style={{ width: 'max-content', height: '25px', margin: 0 }}
    >
      <span className="guide-species-title__name">{speciesName}</span>
      {text}
    </p>
  )
}
