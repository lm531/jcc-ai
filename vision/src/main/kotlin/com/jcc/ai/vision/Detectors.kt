package com.jcc.ai.vision

/** 棋子检测接口。模型权重未训练 —— 未完成。 */
interface UnitDetector { fun detect(frame: Frame): List<UnitDetect> }
/** 装备图标检测接口（计划用模板/小模型）。未完成。 */
interface ItemDetector { fun detect(frame: Frame): List<ItemDetect> }
